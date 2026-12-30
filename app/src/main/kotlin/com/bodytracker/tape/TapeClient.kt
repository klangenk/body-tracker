package com.bodytracker.tape

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

enum class TapeStatus { BLUETOOTH_OFF, SEARCHING, CONNECTING, CONNECTED, INCOMPATIBLE }

sealed interface TapeEvent {
    data class StatusChanged(val status: TapeStatus) : TapeEvent
    data class Reading(val reading: TapeReading) : TapeEvent
}

/**
 * Finds the tape and listens to it. The tape switches itself off after a few seconds without use
 * and accepts one connection at a time, so [events] reconnects for as long as it is collected
 * and lets go of the tape as soon as it isn't.
 */
@SuppressLint("MissingPermission")  // callers check hasPermissions() first
class TapeClient(private val context: Context) {

    private val adapter: BluetoothAdapter? =
        context.getSystemService(BluetoothManager::class.java)?.adapter
    private var lastScanStart = 0L

    val isSupported: Boolean
        get() = adapter != null &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)

    fun hasPermissions(): Boolean = PERMISSIONS.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun events(): Flow<TapeEvent> = bluetoothOn().flatMapLatest { on ->
        if (on) connectAgainAndAgain() else flowOf(TapeEvent.StatusChanged(TapeStatus.BLUETOOTH_OFF))
    }

    private fun bluetoothOn(): Flow<Boolean> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(adapter?.isEnabled == true)
            }
        }
        ContextCompat.registerReceiver(
            context, receiver, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        trySend(adapter?.isEnabled == true)
        awaitClose { context.unregisterReceiver(receiver) }
    }.distinctUntilChanged()

    private fun connectAgainAndAgain(): Flow<TapeEvent> = flow {
        val incompatible = mutableSetOf<String>()
        while (true) {
            emit(TapeEvent.StatusChanged(
                if (incompatible.isEmpty()) TapeStatus.SEARCHING else TapeStatus.INCOMPATIBLE
            ))
            // Android silently ignores apps that start more than five scans in 30 seconds
            delay(lastScanStart + MIN_SCAN_INTERVAL_MS - SystemClock.elapsedRealtime())
            val device = findTape(except = incompatible) ?: continue
            emit(TapeEvent.StatusChanged(TapeStatus.CONNECTING))
            session(device).collect { event ->
                if (event == TapeEvent.StatusChanged(TapeStatus.INCOMPATIBLE)) incompatible += device.address
                emit(event)
            }
        }
    }

    /** Scans until a tape shows up; null if the scan couldn't be started. */
    private suspend fun findTape(except: Set<String>): BluetoothDevice? =
        suspendCancellableCoroutine { continuation ->
            lastScanStart = SystemClock.elapsedRealtime()
            val scanner = adapter?.bluetoothLeScanner
            if (scanner == null) {
                continuation.resume(null)
                return@suspendCancellableCoroutine
            }
            val callback = object : ScanCallback() {
                // Results arrive on the main thread, one after the other
                override fun onScanResult(callbackType: Int, result: ScanResult) {
                    val record = result.scanRecord
                    val isTape = TapeProtocol.isTape(
                        record?.deviceName ?: result.device.name,
                        record?.getManufacturerSpecificData(TapeProtocol.RENPHO_MANUFACTURER_ID)
                    )
                    if (!isTape || result.device.address in except || !continuation.isActive) return
                    stop()
                    continuation.resume(result.device)
                }

                override fun onScanFailed(errorCode: Int) {
                    Log.w(TAG, "Scan failed: $errorCode")
                    if (continuation.isActive) continuation.resume(null)
                }

                fun stop() {
                    // The scanner is gone when Bluetooth was switched off in the meantime
                    if (adapter.isEnabled) scanner.stopScan(this)
                }
            }
            continuation.invokeOnCancellation { callback.stop() }
            scanner.startScan(
                null,
                ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),
                callback
            )
        }

    /** One connection; completes when the tape goes away or can't be used. */
    private fun session(device: BluetoothDevice): Flow<TapeEvent> = callbackFlow {
        val decoder = TapeDecoder()
        val subscribed = AtomicBoolean(false)

        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                    if (!gatt.discoverServices()) close()
                } else {
                    Log.i(TAG, "Tape disconnected, status $status")
                    close()
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    close()
                    return
                }
                val readings = gatt.getService(TapeProtocol.SERVICE)
                    ?.getCharacteristic(TapeProtocol.READINGS)
                val config = readings?.getDescriptor(CLIENT_CONFIG)
                if (config == null) {
                    trySend(TapeEvent.StatusChanged(TapeStatus.INCOMPATIBLE))
                    close()
                    return
                }
                gatt.setCharacteristicNotification(readings, true)
                if (!gatt.enableNotifications(config)) close()
            }

            override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    subscribed.set(true)
                    trySend(TapeEvent.StatusChanged(TapeStatus.CONNECTED))
                } else {
                    close()
                }
            }

            // Android 13 and higher
            override fun onCharacteristicChanged(
                gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray
            ) {
                decoder.decode(value)?.let { trySend(TapeEvent.Reading(it)) }
            }

            @Deprecated("Called up to Android 12")
            @Suppress("DEPRECATION")
            override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
                decoder.decode(characteristic.value)?.let { trySend(TapeEvent.Reading(it)) }
            }
        }

        val gatt = device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
        launch {
            delay(CONNECT_TIMEOUT_MS)
            // The system itself would keep trying for half a minute
            if (!subscribed.get()) close()
        }
        awaitClose {
            gatt?.disconnect()
            gatt?.close()
        }
    }

    private fun BluetoothGatt.enableNotifications(config: BluetoothGattDescriptor): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            writeDescriptor(config, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) == BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            config.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            @Suppress("DEPRECATION")
            writeDescriptor(config)
        }

    companion object {
        /** Up to Android 11, scanning for Bluetooth devices counts as access to the location. */
        val PERMISSIONS: List<String> =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                listOf(Manifest.permission.ACCESS_FINE_LOCATION)
            }

        private val CLIENT_CONFIG: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        private const val TAG = "TapeClient"
        private const val MIN_SCAN_INTERVAL_MS = 6_500L
        private const val CONNECT_TIMEOUT_MS = 10_000L
    }
}
