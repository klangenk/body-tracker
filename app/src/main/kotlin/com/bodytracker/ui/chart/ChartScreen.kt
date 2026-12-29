package com.bodytracker.ui.chart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bodytracker.data.WeightEntry
import com.bodytracker.ui.home.HomeViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChartScreen(viewModel: HomeViewModel) {
    val entries by viewModel.entries.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (entries.size < 2) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                Text(
                    text = "At least 2 entries needed to show the chart",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp)
            ) {
                item { Spacer(Modifier.height(4.dp)) }

                item { WeightChartCard(entries = entries) }

                item {
                    Text(
                        text = "History",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(entries, key = { it.id }) { entry ->
                    EntryRow(entry = entry)
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun WeightChartCard(entries: List<WeightEntry>) {
    val chronological = remember(entries) { entries.reversed() }
    val lineColor = MaterialTheme.colorScheme.primary
    val fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Weight History",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            Canvas(modifier = Modifier.fillMaxWidth().height(220.dp)) {
                val weights = chronological.map { it.weightKg }
                val minW = weights.min()
                val maxW = weights.max()
                val range = (maxW - minW).coerceAtLeast(2f)

                val yLW = 44.dp.toPx(); val xPad = 8.dp.toPx()
                val top = 8.dp.toPx(); val bot = 24.dp.toPx()
                val cL = yLW; val cR = size.width - xPad
                val cT = top; val cB = size.height - bot
                val cW = cR - cL; val cH = cB - cT

                fun x(i: Int) = cL + i.toFloat() / (weights.size - 1).coerceAtLeast(1) * cW
                fun y(w: Float) = cB - ((w - minW) / range) * cH

                drawPath(Path().apply {
                    moveTo(x(0), cB)
                    weights.forEachIndexed { i, w -> lineTo(x(i), y(w)) }
                    lineTo(x(weights.size - 1), cB); close()
                }, Brush.verticalGradient(listOf(fillColor, fillColor.copy(alpha = 0f)), cT, cB))

                drawPath(Path().apply {
                    weights.forEachIndexed { i, w ->
                        if (i == 0) moveTo(x(i), y(w)) else lineTo(x(i), y(w))
                    }
                }, lineColor, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

                weights.forEachIndexed { i, w ->
                    drawCircle(lineColor, 3.5.dp.toPx(), Offset(x(i), y(w)))
                    drawCircle(
                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f),
                        1.8.dp.toPx(),
                        Offset(x(i), y(w))
                    )
                }

                val ls = TextStyle(fontSize = 10.sp, color = labelColor)
                drawText(textMeasurer, "%.1f".format(maxW), Offset(0f, cT - 6.dp.toPx()), ls)
                drawText(textMeasurer, "%.1f".format(minW), Offset(0f, cB - 14.dp.toPx()), ls)
            }
        }
    }
}

@Composable
private fun EntryRow(entry: WeightEntry) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        ) {
            Text(formatEntryWeight(entry.weightKg), style = MaterialTheme.typography.titleLarge)
            Text(
                formatDate(entry.timestamp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatEntryWeight(kg: Float): String =
    if (kg == kg.toLong().toFloat()) "${kg.toLong()} kg" else "%.1f kg".format(kg)

private fun formatDate(ts: Long): String =
    SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date(ts))
