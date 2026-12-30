package com.bodytracker.ui.chart

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bodytracker.R
import com.bodytracker.ui.common.EmptyState
import com.bodytracker.ui.common.HistoryRow
import com.bodytracker.ui.common.ScreenTitle
import com.bodytracker.ui.common.ValueChartCard
import com.bodytracker.ui.common.ValuePoint
import com.bodytracker.ui.home.HomeViewModel

@Composable
fun ChartScreen(viewModel: HomeViewModel, modifier: Modifier = Modifier) {
    val entries by viewModel.entries.collectAsState()
    val points = remember(entries) {
        entries.map { ValuePoint(it.id, it.timestamp, it.weightKg) }
    }

    if (points.isEmpty()) {
        Column(modifier = modifier.fillMaxSize()) {
            ScreenTitle(stringResource(R.string.progress), Modifier.padding(horizontal = 24.dp))
            EmptyState(
                icon = Icons.AutoMirrored.Outlined.ShowChart,
                title = stringResource(R.string.no_chart_title),
                text = stringResource(R.string.no_chart_text)
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)
    ) {
        item { ScreenTitle(stringResource(R.string.progress), Modifier.padding(horizontal = 8.dp)) }

        if (points.size >= 2) {
            item { ValueChartCard(points, unit = stringResource(R.string.unit_kg)) }
        }

        item {
            Text(
                text = stringResource(R.string.history),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 8.dp, top = 28.dp, bottom = 12.dp)
            )
        }

        itemsIndexed(points, key = { _, point -> point.id }) { index, point ->
            HistoryRow(
                point = point,
                previous = points.getOrNull(index + 1),
                unit = stringResource(R.string.unit_kg),
                isFirst = index == 0,
                isLast = index == points.lastIndex,
                onDelete = { viewModel.deleteEntry(entries[index]) },
                deleteHint = if (entries[index].photoPath != null) stringResource(R.string.photo_deleted_too) else null
            )
        }
    }
}
