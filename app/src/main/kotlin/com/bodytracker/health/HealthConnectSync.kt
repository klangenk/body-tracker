package com.bodytracker.health

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Mass
import com.bodytracker.data.WeightDao
import com.bodytracker.data.WeightEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Copies weights to Health Connect, from where Google Health and other apps can read them.
 * One-way: nothing is read back, and photos are never shared.
 */
class HealthConnectSync(private val context: Context, private val dao: WeightDao) {

    enum class Availability { AVAILABLE, NEEDS_INSTALL, UNSUPPORTED }

    private val prefs = context.getSharedPreferences("health_connect", Context.MODE_PRIVATE)
    private val mutex = Mutex()

    /** Entry ids only ever grow, so everything above this one still has to be copied. */
    private var lastSyncedId: Long
        get() = prefs.getLong(KEY_LAST_SYNCED_ID, 0)
        set(value) = prefs.edit { putLong(KEY_LAST_SYNCED_ID, value) }

    private val switchedOn: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)

    fun availability(): Availability = when (HealthConnectClient.getSdkStatus(context)) {
        HealthConnectClient.SDK_AVAILABLE -> Availability.AVAILABLE
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> Availability.NEEDS_INSTALL
        else -> Availability.UNSUPPORTED
    }

    /** Switched on in the app and still allowed in Health Connect, where it can be revoked any time. */
    suspend fun isActive(): Boolean = switchedOn && hasPermission()

    suspend fun pendingCount(): Int = dao.countEntriesAfter(lastSyncedId)

    /** Switches copying on and starts over with all existing entries. */
    suspend fun enable() = mutex.withLock {
        lastSyncedId = 0
        prefs.edit { putBoolean(KEY_ENABLED, true) }
    }

    /** Stops copying. Weights already in Health Connect stay there. */
    fun disable() = prefs.edit { putBoolean(KEY_ENABLED, false) }

    /**
     * Copies all entries that aren't in Health Connect yet.
     * After a failure they stay pending and are picked up by the next call.
     */
    suspend fun sync() = mutex.withLock {
        try {
            if (!isActive()) return@withLock
            val client = HealthConnectClient.getOrCreate(context)
            dao.getEntriesAfter(lastSyncedId).chunked(MAX_RECORDS_PER_CALL).forEach { chunk ->
                client.insertRecords(chunk.map { it.toRecord() })
                lastSyncedId = chunk.last().id
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Copying weights to Health Connect failed", e)
        }
    }

    /** Takes an entry that was deleted in the app out of Health Connect as well. */
    suspend fun delete(entry: WeightEntry) = mutex.withLock {
        try {
            // Anything newer was never copied
            if (!isActive() || entry.id > lastSyncedId) return@withLock
            HealthConnectClient.getOrCreate(context).deleteRecords(
                WeightRecord::class,
                recordIdsList = emptyList(),
                clientRecordIdsList = listOf(entry.clientRecordId)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Deleting a weight from Health Connect failed", e)
        }
    }

    private suspend fun hasPermission(): Boolean {
        if (availability() != Availability.AVAILABLE) return false
        return try {
            HealthConnectClient.getOrCreate(context).permissionController
                .getGrantedPermissions().containsAll(PERMISSIONS)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Reading Health Connect permissions failed", e)
            false
        }
    }

    private fun WeightEntry.toRecord(): WeightRecord {
        val time = Instant.ofEpochMilli(timestamp)
        return WeightRecord(
            time = time,
            zoneOffset = ZoneId.systemDefault().rules.getOffset(time),
            // Rounded as displayed, so 80.7f doesn't arrive as 80.69999
            weight = Mass.kilograms((weightKg * 10).roundToInt() / 10.0),
            // Health Connect skips records whose id it already has
            metadata = Metadata.manualEntry(clientRecordId = clientRecordId)
        )
    }

    /** The timestamp keeps ids distinct from those of an earlier installation, where counting also began at 1. */
    private val WeightEntry.clientRecordId: String
        get() = "weight-$timestamp-$id"

    companion object {
        val PERMISSIONS = setOf(HealthPermission.getWritePermission(WeightRecord::class))

        private const val TAG = "HealthConnectSync"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_LAST_SYNCED_ID = "last_synced_id"
        private const val MAX_RECORDS_PER_CALL = 1000
    }
}
