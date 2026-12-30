package com.bodytracker.ui.body

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bodytracker.R
import com.bodytracker.data.BodySite
import com.bodytracker.ui.common.HistoryRow
import com.bodytracker.ui.common.ScreenTitle
import com.bodytracker.ui.common.ValueChartCard
import com.bodytracker.ui.common.ValuePoint
import com.bodytracker.ui.common.formatChange
import com.bodytracker.ui.common.formatDate
import com.bodytracker.ui.common.formatValue

@Composable
fun BodyScreen(
    viewModel: BodyViewModel,
    onMeasure: () -> Unit,
    onOpenSite: (BodySite) -> Unit,
    modifier: Modifier = Modifier
) {
    val history by viewModel.history.collectAsState()
    val selection by viewModel.selection.collectAsState()
    // What was measured before stays visible when it is no longer chosen
    val sites = BodySite.entries.filter { it in selection.sites || it in history }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScreenTitle(stringResource(R.string.body), Modifier.weight(1f).padding(horizontal = 8.dp))
            ChooseSitesButton(selection, onChange = viewModel::choose)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column {
                    sites.forEachIndexed { index, site ->
                        if (index > 0) {
                            HorizontalDivider(
                                Modifier.padding(horizontal = 20.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                        SiteRow(site, history[site].orEmpty(), onClick = { onOpenSite(site) })
                    }
                }
            }
        }
        Button(
            onClick = onMeasure,
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 24.dp)
                .fillMaxWidth()
                .height(56.dp),
            shape = MaterialTheme.shapes.medium
        ) {
            Text(stringResource(R.string.measure), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun SiteRow(site: BodySite, points: List<ValuePoint>, onClick: () -> Unit) {
    val latest = points.firstOrNull()
    val previous = points.getOrNull(1)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clickable(enabled = latest != null, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(site.label), style = MaterialTheme.typography.titleMedium)
            Text(
                latest?.let { formatDate(it.timestamp) } ?: stringResource(R.string.not_measured),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (latest != null) {
            Column(horizontalAlignment = Alignment.End) {
                Text(formatValue(latest.value, stringResource(R.string.unit_cm)), style = MaterialTheme.typography.titleMedium)
                if (previous != null) {
                    Text(
                        formatChange(previous.value, latest.value, stringResource(R.string.unit_cm)) ?: stringResource(R.string.no_change),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun BodySiteScreen(
    viewModel: BodyViewModel,
    site: BodySite,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val history by viewModel.history.collectAsState()
    val points = history[site].orEmpty()

    LazyColumn(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            IconButton(onClick = onBack, modifier = Modifier.padding(top = 8.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            ScreenTitle(stringResource(site.label), Modifier.padding(horizontal = 8.dp))
        }
        if (points.size >= 2) {
            item {
                ValueChartCard(points, unit = stringResource(R.string.unit_cm))
                Spacer(Modifier.height(24.dp))
            }
        }
        itemsIndexed(points, key = { _, point -> point.id }) { index, point ->
            HistoryRow(
                point = point,
                previous = points.getOrNull(index + 1),
                unit = stringResource(R.string.unit_cm),
                isFirst = index == 0,
                isLast = index == points.lastIndex,
                onDelete = {
                    viewModel.delete(point)
                    // Nothing is left to show here
                    if (points.size == 1) onBack()
                }
            )
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
