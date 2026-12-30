package com.bodytracker.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.bodytracker.R
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/** One value of a series, such as a weight or a body measurement. */
data class ValuePoint(val id: Long, val timestamp: Long, val value: Float)

/** Chart with the current value on top; needs at least two [points], newest first. */
@Composable
fun ValueChartCard(points: List<ValuePoint>, unit: String) {
    val chronological = remember(points) { points.reversed() }
    // Point under the finger; the header shows the latest one otherwise
    var selected by remember(points) { mutableStateOf<ValuePoint?>(null) }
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
                        text = if (selected == null) stringResource(R.string.current) else formatDate(shown.timestamp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatValue(shown.value, unit),
                        style = MaterialTheme.typography.displaySmall
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.since, formatDate(first.timestamp)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatChange(first.value, shown.value, unit) ?: stringResource(R.string.no_change),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            ValueChart(
                points = chronological,
                unit = unit,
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
private fun ValueChart(
    points: List<ValuePoint>,
    unit: String,
    selected: ValuePoint?,
    onSelect: (ValuePoint?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = colors.onSurfaceVariant)
    val textMeasurer = rememberTextMeasurer()

    val ticks = remember(points) {
        axisTicks(points.minOf { it.value }, points.maxOf { it.value })
    }
    val yLabels = remember(ticks, labelStyle) {
        ticks.map { textMeasurer.measure(formatNumber(it), labelStyle) }
    }
    val firstDate = remember(points, labelStyle) {
        textMeasurer.measure(formatDate(points.first().timestamp), labelStyle)
    }
    val lastDate = remember(points, labelStyle) {
        textMeasurer.measure(formatDate(points.last().timestamp), labelStyle)
    }

    val start = points.first().timestamp
    val span = (points.last().timestamp - start).coerceAtLeast(1L)
    // Horizontal position as a fraction, so that gaps between points stay visible
    fun fraction(point: ValuePoint) = (point.timestamp - start).toFloat() / span

    val gutterPx = yLabels.maxOf { it.size.width }.toFloat()

    fun pointAt(x: Float, width: Float, left: Float, right: Float): ValuePoint {
        val touched = ((x - left) / (width - left - right)).coerceIn(0f, 1f)
        return points.minBy { abs(fraction(it) - touched) }
    }

    val description = stringResource(
        R.string.chart_description,
        formatDate(points.first().timestamp),
        formatDate(points.last().timestamp),
        formatValue(points.first().value, unit),
        formatValue(points.last().value, unit)
    )
    Canvas(
        modifier = modifier
            .semantics { contentDescription = description }
            .pointerInput(points, gutterPx) {
                val left = gutterPx + 12.dp.toPx()
                val right = 6.dp.toPx()
                detectTapGestures(onPress = {
                    onSelect(pointAt(it.x, size.width.toFloat(), left, right))
                    // A cancelled press has turned into a drag, which clears the selection itself
                    if (tryAwaitRelease()) onSelect(null)
                })
            }
            .pointerInput(points, gutterPx) {
                val left = gutterPx + 12.dp.toPx()
                val right = 6.dp.toPx()
                detectHorizontalDragGestures(
                    onDragEnd = { onSelect(null) },
                    onDragCancel = { onSelect(null) }
                ) { change, _ ->
                    onSelect(pointAt(change.position.x, size.width.toFloat(), left, right))
                }
            }
    ) {
        val left = gutterPx + 12.dp.toPx()
        val right = size.width - 6.dp.toPx()
        val top = yLabels.first().size.height / 2f
        val bottom = size.height - firstDate.size.height - 12.dp.toPx()

        fun x(point: ValuePoint) = left + fraction(point) * (right - left)
        fun y(value: Float) =
            bottom - (value - ticks.first()) / (ticks.last() - ticks.first()) * (bottom - top)

        ticks.forEachIndexed { i, tick ->
            val label = yLabels[i]
            drawLine(colors.outlineVariant, Offset(left, y(tick)), Offset(size.width, y(tick)), 1.dp.toPx())
            drawText(label, topLeft = Offset(gutterPx - label.size.width, y(tick) - label.size.height / 2f))
        }

        val dateY = size.height - firstDate.size.height
        drawText(firstDate, topLeft = Offset(left, dateY))
        drawText(lastDate, topLeft = Offset(size.width - lastDate.size.width, dateY))

        val line = Path().apply {
            points.forEachIndexed { i, point ->
                if (i == 0) moveTo(x(point), y(point.value)) else lineTo(x(point), y(point.value))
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

        val marked = selected ?: points.last()
        val center = Offset(x(marked), y(marked.value))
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
fun HistoryRow(
    point: ValuePoint,
    previous: ValuePoint?,
    unit: String,
    isFirst: Boolean,
    isLast: Boolean,
    onDelete: () -> Unit,
    /** What else is lost with the entry, if anything. */
    deleteHint: String? = null
) {
    var confirmingDelete by remember { mutableStateOf(false) }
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
                    .padding(start = 20.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(formatValue(point.value, unit), style = MaterialTheme.typography.titleMedium)
                    Text(
                        formatDateTime(point.timestamp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (previous != null) {
                    Text(
                        formatChange(previous.value, point.value, unit) ?: stringResource(R.string.no_change),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { confirmingDelete = true }) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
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
    if (confirmingDelete) {
        val entry = "${formatValue(point.value, unit)} · ${formatDateTime(point.timestamp)}"
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text(stringResource(R.string.delete_entry)) },
            text = { Text(listOfNotNull(entry, deleteHint).joinToString("\n\n")) },
            confirmButton = {
                TextButton(onClick = { confirmingDelete = false; onDelete() }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDelete = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
