package com.bodytracker.ui.body

import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bodytracker.R
import com.bodytracker.data.BodySite
import com.bodytracker.tape.TapeClient
import com.bodytracker.tape.TapeStatus
import com.bodytracker.ui.common.BigReadout
import com.bodytracker.ui.common.ScreenTitle
import com.bodytracker.ui.common.ValuePoint
import com.bodytracker.ui.common.formatChange
import com.bodytracker.ui.common.formatDate
import com.bodytracker.ui.common.formatNumber
import com.bodytracker.ui.common.formatValue

@Composable
fun MeasureScreen(
    bodyViewModel: BodyViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MeasureViewModel = viewModel(factory = MeasureViewModel.Factory)
) {
    val state by viewModel.state.collectAsState()
    val history by bodyViewModel.history.collectAsState()
    val selection by bodyViewModel.selection.collectAsState()
    val unit = stringResource(R.string.unit_cm)
    var enterManually by rememberSaveable { mutableStateOf(false) }

    KeepScreenOn()
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshPermission()
        onPauseOrDispose { }
    }
    // Only while this screen is in front: the tape accepts a single connection
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, state.tapePermitted) {
        if (state.tapeSupported && state.tapePermitted) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { viewModel.listenToTape() }
        }
    }
    // Eyes are on the tape, so a save can be felt
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(state.lastSaved) {
        if (state.lastSaved != null) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                    ChooseSitesButton(selection, onChange = bodyViewModel::choose)
                }
                ScreenTitle(stringResource(R.string.measure), Modifier.padding(horizontal = 24.dp))
                SiteChips(state, onSelect = viewModel::select)
            }

            val selected = state.selected
            if (selected != null) {
                CurrentSite(selected, state, history[selected]?.firstOrNull())
            } else {
                AllDone()
            }

            Column(
                Modifier.padding(horizontal = 24.dp).padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                state.lastSaved?.let { saved ->
                    val savedSite = BodySite.fromKey(saved.site)?.let { stringResource(it.label) }.orEmpty()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.site_saved, savedSite, formatValue(saved.centimeters, unit)),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = viewModel::undo) { Text(stringResource(R.string.undo)) }
                    }
                }
                TapeCard(state, onPermissionResult = viewModel::refreshPermission)
                Spacer(Modifier.height(16.dp))
                if (selected != null) {
                    val millimeters = state.reading?.millimeters
                    Button(
                        onClick = { millimeters?.let(viewModel::save) },
                        enabled = millimeters != null && millimeters in MeasureViewModel.VALID_MILLIMETERS,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(stringResource(R.string.save), style = MaterialTheme.typography.labelLarge)
                    }
                    TextButton(onClick = { enterManually = true }, modifier = Modifier.padding(top = 4.dp)) {
                        Text(stringResource(R.string.enter_manually))
                    }
                } else {
                    Button(
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(stringResource(R.string.done), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    val site = state.selected
    if (enterManually && site != null) {
        ManualEntryDialog(
            site = site,
            onSave = { viewModel.save(it); enterManually = false },
            onDismiss = { enterManually = false }
        )
    }
}

@Composable
private fun SiteChips(state: MeasureState, onSelect: (BodySite) -> Unit) {
    // Follows the selection, which moves on by itself after each save
    val scroll = rememberScrollState()
    LaunchedEffect(state.selected, state.sites) {
        val index = state.sites.indexOf(state.selected)
        if (index >= 0) scroll.animateScrollTo(scroll.maxValue * index / state.sites.lastIndex.coerceAtLeast(1))
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .horizontalScroll(scroll)
            .padding(horizontal = 24.dp)
    ) {
        state.sites.forEach { site ->
            FilterChip(
                selected = site == state.selected,
                onClick = { onSelect(site) },
                label = { Text(stringResource(site.label)) },
                leadingIcon = if (site in state.saved) {
                    { Icon(Icons.Default.Check, contentDescription = stringResource(R.string.saved), Modifier.size(18.dp)) }
                } else null
            )
        }
    }
}

@Composable
private fun CurrentSite(site: BodySite, state: MeasureState, latest: ValuePoint?) {
    val reading = state.reading
    val unit = stringResource(R.string.unit_cm)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(site.label), style = MaterialTheme.typography.titleLarge)
        BigReadout(reading?.let { formatNumber(it.millimeters / 10f) } ?: "–", unit)
        Spacer(Modifier.height(4.dp))
        Text(
            text = when {
                state.outOfRange -> stringResource(R.string.length_out_of_range)
                latest == null -> stringResource(R.string.not_measured)
                reading == null || reading.millimeters == 0 ->
                    stringResource(
                        R.string.last_measured, formatValue(latest.value, unit), formatDate(latest.timestamp)
                    )
                else -> {
                    val change = formatChange(latest.value, reading.millimeters / 10f, unit)
                    if (change == null) stringResource(R.string.same_as_on, formatDate(latest.timestamp))
                    else stringResource(R.string.change_since, change, formatDate(latest.timestamp))
                }
            },
            style = MaterialTheme.typography.bodyLarge,
            color = if (state.outOfRange) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AllDone() {
    Column(
        Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Default.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.all_measured), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(R.string.measure_again_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** State of the tape, with the button that gets it one step further. */
@Composable
private fun TapeCard(state: MeasureState, onPermissionResult: () -> Unit) {
    val context = LocalContext.current
    var denied by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        denied = !granted.values.all { it }
        onPermissionResult()
    }
    val enableBluetooth = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { }

    val text: String
    var action: Pair<String, () -> Unit>? = null
    when {
        !state.tapeSupported ->
            text = stringResource(R.string.tape_unsupported_device)
        !state.tapePermitted && denied -> {
            text = stringResource(R.string.tape_permission_denied)
            action = stringResource(R.string.settings) to {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                )
            }
        }
        !state.tapePermitted -> {
            text = stringResource(R.string.tape_offer)
            action = stringResource(R.string.tape_connect) to { permissionLauncher.launch(TapeClient.PERMISSIONS.toTypedArray()) }
        }
        state.tapeStatus == TapeStatus.BLUETOOTH_OFF -> {
            text = stringResource(R.string.tape_bluetooth_off)
            action = stringResource(R.string.tape_bluetooth_turn_on) to { enableBluetooth.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) }
        }
        state.tapeStatus == TapeStatus.CONNECTING -> text = stringResource(R.string.tape_connecting)
        state.tapeStatus == TapeStatus.INCOMPATIBLE ->
            text = stringResource(R.string.tape_incompatible)
        state.tapeStatus == TapeStatus.CONNECTED && state.reading?.circumferenceMode == false ->
            text = stringResource(R.string.tape_length_mode)
        state.tapeStatus == TapeStatus.CONNECTED ->
            text = stringResource(R.string.tape_connected)
        else -> text = stringResource(R.string.tape_searching)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            val connected = state.tapeStatus == TapeStatus.CONNECTED
            Icon(
                if (connected) Icons.Default.BluetoothConnected else Icons.Default.Bluetooth,
                contentDescription = null,
                tint = if (connected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(12.dp))
            // With large text there is no room for both next to each other
            val stacked = LocalDensity.current.fontScale > 1.2f
            Column(Modifier.weight(1f)) {
                Text(text, style = MaterialTheme.typography.bodyMedium)
                if (stacked) action?.let { (label, onClick) ->
                    TextButton(onClick = onClick, modifier = Modifier.align(Alignment.End)) { Text(label) }
                }
            }
            if (!stacked) action?.let { (label, onClick) ->
                TextButton(onClick = onClick) { Text(label) }
            }
        }
    }
}

@Composable
private fun ManualEntryDialog(site: BodySite, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val millimeters = MeasureViewModel.parseCentimeters(text)
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(site.label)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                suffix = { Text(stringResource(R.string.unit_cm)) },
                supportingText = { Text(stringResource(R.string.length_range)) },
                isError = text.isNotEmpty() && millimeters == null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { millimeters?.let(onSave) }),
                modifier = Modifier.focusRequester(focusRequester)
            )
        },
        confirmButton = {
            TextButton(onClick = { millimeters?.let(onSave) }, enabled = millimeters != null) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun KeepScreenOn() {
    val window = (LocalContext.current as? Activity)?.window ?: return
    DisposableEffect(window) {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
}
