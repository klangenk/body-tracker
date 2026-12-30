package com.bodytracker.ui.body

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.bodytracker.R
import com.bodytracker.data.BodySite
import com.bodytracker.data.SiteSelection

/** Opens the dialog that decides what is measured, and on which sides. */
@Composable
fun ChooseSitesButton(selection: SiteSelection, onChange: (SiteSelection) -> Unit, modifier: Modifier = Modifier) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    IconButton(onClick = { choosing = true }, modifier = modifier) {
        Icon(
            Icons.Default.Checklist,
            contentDescription = stringResource(R.string.choose_sites),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    if (choosing) {
        ChooseSitesDialog(
            initial = selection,
            onSave = { onChange(it); choosing = false },
            onDismiss = { choosing = false }
        )
    }
}

@Composable
private fun ChooseSitesDialog(initial: SiteSelection, onSave: (SiteSelection) -> Unit, onDismiss: () -> Unit) {
    var selection by rememberSaveable { mutableStateOf(initial) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.choose_sites)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                BodySite.parts.forEach { part ->
                    val chosen = part in selection.chosen
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(chosen, role = Role.Checkbox) { on ->
                                selection = selection.copy(chosen = selection.chosen.with(part, on))
                            }
                    ) {
                        Checkbox(checked = chosen, onCheckedChange = null)
                        Spacer(Modifier.width(16.dp))
                        Text(stringResource(part.label), style = MaterialTheme.typography.bodyLarge)
                    }
                    if (chosen && part.hasSides) {
                        val split = part in selection.split
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .toggleable(split, role = Role.Switch) { on ->
                                    selection = selection.copy(split = selection.split.with(part, on))
                                }
                                // Lines up with the name of the part
                                .padding(start = 40.dp)
                        ) {
                            Text(
                                stringResource(R.string.split_sides),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(16.dp))
                            Switch(checked = split, onCheckedChange = null)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(selection) }, enabled = selection.chosen.isNotEmpty()) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

private fun Set<BodySite>.with(site: BodySite, included: Boolean) = if (included) this + site else this - site
