package com.bodytracker.ui.chart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.bodytracker.data.WeightEntry
import com.bodytracker.ui.common.EmptyState
import com.bodytracker.ui.common.ScreenTitle
import com.bodytracker.ui.common.formatChange
import com.bodytracker.ui.common.formatDate
import com.bodytracker.ui.common.formatDateTime
import com.bodytracker.ui.common.formatNumber
import com.bodytracker.ui.common.formatWeight
import com.bodytracker.ui.home.HomeViewModel
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

@Composable
fun ChartScreen(viewModel: HomeViewModel, modifier: Modifier = Modifier) {
    val entries by viewModel.entries.collectAsState()

    if (entries.size < 2) {
        Column(modifier = modifier.fillMaxSize()) {
            ScreenTitle("Progress", Modifier.padding(horizontal = 24.dp))
            EmptyState(
                icon = Icons.AutoMirrored.Outlined.ShowChart,
                title = "No chart yet",
                text = "Your progress appears here once you have two entries."
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)
    ) {
        item { ScreenTitle("Progress", Modifier.padding(horizontal = 8.dp)) }

        item { WeightChartCard(entries = entries) }

        item {
            Text(
                text = "History",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 8.dp, top = 28.dp, bottom = 12.dp)
            )
        }

        itemsIndexed(entries, key = { _, entry -> entry.id }) { index, entry ->
            EntryRow(
                entry = entry,
                previous = entries.getOrNull(index + 1),
                isFirst = index == 0,
                isLast = index == entries.lastIndex
            )
        }
    }
}

@Composable
private fun WeightChartCard(entries: List<WeightEntry>) {
    val chronological = remember(entries) { entries.reversed() }
    // Entry under the finger; the header shows the latest one otherwise
    var selected by remember(entries) { mutableStateOf<WeightEntry?>(null) }
    val shown = selected ?: chronological.last()
    val first = chronological.first()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (selected == null) "Current" else formatDate(shown.timestamp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatWeight(shown.weightKg),
                        style = MaterialTheme.typography.displaySmall
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Since ${formatDate(first.timestamp)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatChange(first.weightKg, shown.weightKg) ?: "No change",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            WeightChart(
                entries = chronological,
                selected = selected,
                onSelect = { selected = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            )
        }
    }
}

@Composable
private fun WeightChart(
    entries: List<WeightEntry>,
    selected: WeightEntry?,
    onSelect: (WeightEntry?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = colors.onSurfaceVariant)
    val textMeasurer = rememberTextMeasurer()

    val ticks = remember(entries) {
        axisTicks(entries.minOf { it.weightKg }, entries.maxOf { it.weightKg })
    }
    val yLabels = remember(ticks, labelStyle) {
        ticks.map { textMeasurer.measure(formatNumber(it), labelStyle) }
    }
    val firstDate = remember(entries, labelStyle) {
        textMeasurer.measure(formatDate(entries.first().timestamp), labelStyle)
    }
    val lastDate = remember(entries, labelStyle) {
        textMeasurer.measure(formatDate(entries.last().timestamp), labelStyle)
    }

    val start = entries.first().timestamp
    val span = (entries.last().timestamp - start).coerceAtLeast(1L)
    // Horizontal position as a fraction, so that gaps between entries stay visible
    fun fraction(entry: WeightEntry) = (entry.timestamp - start).toFloat() / span

    val gutterPx = yLabels.maxOf { it.size.width }.toFloat()

    fun entryAt(x: Float, width: Float, left: Float, right: Float): WeightEntry {
        val touched = ((x - left) / (width - left - right)).coerceIn(0f, 1f)
        return entries.minBy { abs(fraction(it) - touched) }
    }

    Canvas(
        modifier = modifier
            .semantics {
                contentDescription = "Weight from ${formatDate(entries.first().timestamp)} to " +
                    "${formatDate(entries.last().timestamp)}: " +
                    "${formatWeight(entries.first().weightKg)} to ${formatWeight(entries.last().weightKg)}"
            }
            .pointerInput(entries, gutterPx) {
                val left = gutterPx + 12.dp.toPx()
                val right = 6.dp.toPx()
                detectTapGestures(onPress = {
                    onSelect(entryAt(it.x, size.width.toFloat(), left, right))
                    // A cancelled press has turned into a drag, which clears the selection itself
                    if (tryAwaitRelease()) onSelect(null)
                })
            }
            .pointerInput(entries, gutterPx) {
                val left = gutterPx + 12.dp.toPx()
                val right = 6.dp.toPx()
                detectHorizontalDragGestures(
                    onDragEnd = { onSelect(null) },
                    onDragCancel = { onSelect(null) }
                ) { change, _ ->
                    onSelect(entryAt(change.position.x, size.width.toFloat(), left, right))
                }
            }
    ) {
        val left = gutterPx + 12.dp.toPx()
        val right = size.width - 6.dp.toPx()
        val top = yLabels.first().size.height / 2f
        val bottom = size.height - firstDate.size.height - 12.dp.toPx()

        fun x(entry: WeightEntry) = left + fraction(entry) * (right - left)
        fun y(kg: Float) =
            bottom - (kg - ticks.first()) / (ticks.last() - ticks.first()) * (bottom - top)

        ticks.forEachIndexed { i, tick ->
            val label = yLabels[i]
            drawLine(colors.outlineVariant, Offset(left, y(tick)), Offset(size.width, y(tick)), 1.dp.toPx())
            drawText(label, topLeft = Offset(gutterPx - label.size.width, y(tick) - label.size.height / 2f))
        }

        val dateY = size.height - firstDate.size.height
        drawText(firstDate, topLeft = Offset(left, dateY))
        drawText(lastDate, topLeft = Offset(size.width - lastDate.size.width, dateY))

        val line = Path().apply {
            entries.forEachIndexed { i, entry ->
                if (i == 0) moveTo(x(entry), y(entry.weightKg)) else lineTo(x(entry), y(entry.weightKg))
            }
        }
        val area = Path().apply {
            addPath(line)
            lineTo(right, bottom)
            lineTo(left, bottom)
            close()
        }
        drawPath(
            area,
            Brush.verticalGradient(
                listOf(colors.primary.copy(alpha = 0.16f), colors.primary.copy(alpha = 0f)), top, bottom
            )
        )
        drawPath(
            line,
            colors.primary,
            style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val marked = selected ?: entries.last()
        val center = Offset(x(marked), y(marked.weightKg))
        if (selected != null) {
            drawLine(colors.outline, Offset(center.x, top), Offset(center.x, bottom), 1.dp.toPx())
        }
        drawCircle(colors.surface, 6.dp.toPx(), center)
        drawCircle(colors.primary, 4.dp.toPx(), center)
    }
}

/** Round axis values enclosing [min]..[max], at most six of them. */
private fun axisTicks(min: Float, max: Float): List<Float> {
    val steps = listOf(0.5f, 1f, 2f, 5f, 10f, 20f, 50f)
    val step = steps.firstOrNull { (max - min) / it <= 4f } ?: steps.last()
    var low = floor(min / step).toInt()
    var high = ceil(max / step).toInt()
    if (low == high) { low--; high++ }
    return (low..high).map { it * step }
}

@Composable
private fun EntryRow(entry: WeightEntry, previous: WeightEntry?, isFirst: Boolean, isLast: Boolean) {
    // Rows form one continuous card: only the outer corners are rounded
    val none = CornerSize(0.dp)
    val base = MaterialTheme.shapes.large
    val shape = base.copy(
        topStart = if (isFirst) base.topStart else none,
        topEnd = if (isFirst) base.topEnd else none,
        bottomStart = if (isLast) base.bottomStart else none,
        bottomEnd = if (isLast) base.bottomEnd else none
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(formatWeight(entry.weightKg), style = MaterialTheme.typography.titleMedium)
                    Text(
                        formatDateTime(entry.timestamp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (previous != null) {
                    Text(
                        formatChange(previous.weightKg, entry.weightKg) ?: "No change",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!isLast) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
    }
}
