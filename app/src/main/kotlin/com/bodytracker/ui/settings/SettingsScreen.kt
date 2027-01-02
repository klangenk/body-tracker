package com.bodytracker.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bodytracker.R
import com.bodytracker.health.HealthConnectSync
import com.bodytracker.health.HealthConnectSync.Availability
import com.bodytracker.ui.common.ScreenTitle
import java.time.LocalDate

private const val PRIVACY_POLICY_URL = "https://klangenk.github.io/body-tracker/privacy.html"

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val state by viewModel.state.collectAsState()
    val backupState by viewModel.backupState.collectAsState()
    val available = state.availability == Availability.AVAILABLE

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
        viewModel::onPermissionResult
    )

    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(top = 8.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
        }
        ScreenTitle(stringResource(R.string.settings), Modifier.padding(horizontal = 8.dp))

        LanguageCard()
        Spacer(Modifier.height(16.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .toggleable(
                            value = state.active,
                            enabled = available,
                            role = Role.Switch,
                            onValueChange = { on ->
                                if (on) permissionLauncher.launch(HealthConnectSync.PERMISSIONS)
                                else viewModel.disable()
                            }
                        )
                        .padding(20.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.health_connect), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.health_connect_text),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        statusText(state)?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Switch(checked = state.active, onCheckedChange = null, enabled = available)
                }
                if (available) {
                    HorizontalDivider(
                        Modifier.padding(horizontal = 20.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    LinkRow(stringResource(R.string.health_connect_open)) {
                        // Its start page, which leads to both the data and the permissions
                        context.startActivity(Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS))
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        BackupCard(backupState, onExport = viewModel::exportTo, onImport = viewModel::importFrom)
        Spacer(Modifier.height(16.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            LinkRow(stringResource(R.string.privacy_policy)) { uriHandler.openUri(PRIVACY_POLICY_URL) }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun LinkRow(text: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable(onClick = onClick).padding(20.dp)
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Icon(
            Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun statusText(state: HealthConnectState): String? = when {
    state.availability == Availability.NEEDS_INSTALL -> stringResource(R.string.health_connect_needs_install)
    state.availability == Availability.UNSUPPORTED -> stringResource(R.string.health_connect_unsupported)
    state.permissionDenied -> stringResource(R.string.health_connect_permission)
    !state.active -> null
    state.pending == 0 -> stringResource(R.string.health_connect_all_shared)
    else -> pluralStringResource(R.plurals.health_connect_pending, state.pending, state.pending)
}

private const val ZIP = "application/zip"

@Composable
private fun BackupCard(state: BackupState, onExport: (Uri) -> Unit, onImport: (Uri) -> Unit) {
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ZIP)) { uri ->
        uri?.let(onExport)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onImport)
    }
    val idle = state != BackupState.Running

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column {
            Column(Modifier.padding(20.dp)) {
                Text(stringResource(R.string.backup), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.backup_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                backupText(state)?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }
            BackupRow(stringResource(R.string.backup_export), idle) {
                exportLauncher.launch("body-tracker-${LocalDate.now()}.zip")
            }
            BackupRow(stringResource(R.string.backup_import), idle) { importLauncher.launch(arrayOf(ZIP)) }
        }
    }
}

@Composable
private fun BackupRow(text: String, enabled: Boolean, onClick: () -> Unit) {
    HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant)
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(20.dp)
    )
}

@Composable
private fun backupText(state: BackupState): String? = when (state) {
    BackupState.Idle -> null
    BackupState.Running -> stringResource(R.string.backup_running)
    BackupState.Exported -> stringResource(R.string.backup_exported)
    is BackupState.Imported -> pluralStringResource(R.plurals.backup_imported, state.entries, state.entries)
    BackupState.ExportFailed -> stringResource(R.string.backup_export_failed)
    BackupState.ImportFailed -> stringResource(R.string.backup_import_failed)
}

/** Null stands for the language of the system. */
private val languages = listOf(
    null to R.string.language_system,
    "en" to R.string.language_english,
    "de" to R.string.language_german
)

@Composable
private fun LanguageCard() {
    var choosing by rememberSaveable { mutableStateOf(false) }
    // Changing it recreates the activity, so this is always up to date
    val current = AppCompatDelegate.getApplicationLocales()[0]?.language
    val currentLabel = languages.find { it.first == current }?.second ?: R.string.language_system

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(Modifier.clickable { choosing = true }.padding(20.dp)) {
            Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(currentLabel),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text(stringResource(R.string.language)) },
            text = {
                Column(Modifier.selectableGroup()) {
                    languages.forEach { (tag, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(
                                    selected = label == currentLabel,
                                    role = Role.RadioButton,
                                    onClick = {
                                        choosing = false
                                        AppCompatDelegate.setApplicationLocales(
                                            LocaleListCompat.forLanguageTags(tag.orEmpty())
                                        )
                                    }
                                )
                        ) {
                            RadioButton(selected = label == currentLabel, onClick = null)
                            Spacer(Modifier.width(16.dp))
                            Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { choosing = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
