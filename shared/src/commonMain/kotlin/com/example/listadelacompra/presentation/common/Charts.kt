package com.example.listadelacompra.presentation.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * One value of a chart: [label] and [valueText] are what is read, [value] (null when unknown) sets
 * the size of its mark in [color]. [isPart] marks a value that is part of the one before it, shown
 * indented under it.
 */
data class ChartEntry(
    val label: String,
    val value: Double?,
    val valueText: String,
    val color: Color,
    val isPart: Boolean = false
)

/**
 * A horizontal bar per entry, all on the same scale (the largest value fills the width), with its
 * label and value written above the bar. Unknown values show no bar.
 */
@Composable
fun BarChart(entries: List<ChartEntry>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val max = entries.maxOfOrNull { it.value ?: 0.0 }?.takeIf { it > 0 } ?: 1.0
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        entries.forEach { entry ->
            val description = stringResource(Res.string.chart_bar_description, entry.label, entry.valueText)
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .padding(start = if (entry.isPart) 16.dp else 0.dp)
                    .clearAndSetSemantics { contentDescription = description }
            ) {
                Row {
                    Text(
                        entry.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (entry.isPart) colors.onSurfaceVariant else colors.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        entry.valueText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (entry.isPart) FontWeight.Normal else FontWeight.SemiBold
                    )
                }
                val fraction = ((entry.value ?: 0.0) / max).toFloat().coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (entry.isPart) 6.dp else 10.dp)
                        .clip(BarShape)
                        .background(colors.surfaceContainer)
                ) {
                    if (fraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(if (entry.isPart) 6.dp else 10.dp)
                                .clip(BarShape)
                                .background(entry.color)
                        )
                    }
                }
            }
        }
    }
}

/**
 * A ring split among [entries] by their share of the total, clockwise from the top, with a small
 * gap between slices; [center] is drawn in the middle. Below it, a legend with each entry's value
 * and share. Entries with no value or zero take no slice but stay in the legend.
 */
@Composable
fun PieChart(
    entries: List<ChartEntry>,
    modifier: Modifier = Modifier,
    size: Dp = 168.dp,
    strokeWidth: Dp = 28.dp,
    center: @Composable () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val total = entries.sumOf { it.value?.coerceAtLeast(0.0) ?: 0.0 }
    val shares = entries.map { entry -> if (total > 0) ((entry.value ?: 0.0).coerceAtLeast(0.0) / total).toFloat() else 0f }
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size).clearAndSetSemantics { }) {
            val gapColor = colors.surfaceContainerLowest
            Canvas(modifier = Modifier.size(size)) {
                val stroke = strokeWidth.toPx()
                val inset = stroke / 2
                val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
                val topLeft = Offset(inset, inset)
                drawArc(colors.surfaceContainer, 0f, 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
                val slices = entries.indices.filter { shares[it] > 0f }
                var start = -90f
                slices.forEach { index ->
                    val sweep = 360f * shares[index]
                    drawArc(entries[index].color, start, sweep, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
                    start += sweep
                }
                // A thin line in the card's color between slices, so neighbours never touch.
                if (slices.size > 1) {
                    val radius = this.size.minDimension / 2
                    var angle = -90f
                    slices.forEach { index ->
                        val radians = angle.toDouble() * kotlin.math.PI / 180
                        val direction = Offset(kotlin.math.cos(radians).toFloat(), kotlin.math.sin(radians).toFloat())
                        drawLine(
                            gapColor,
                            start = this.center + direction * (radius - stroke - 1f),
                            end = this.center + direction * (radius + 1f),
                            strokeWidth = 2.dp.toPx()
                        )
                        angle += 360f * shares[index]
                    }
                }
            }
            center()
        }
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            entries.forEachIndexed { index, entry ->
                val percent = stringResource(Res.string.chart_percent, (shares[index] * 100).roundToInt())
                val description = stringResource(Res.string.chart_pie_description, entry.label, entry.valueText, percent)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.clearAndSetSemantics { contentDescription = description }
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(entry.color)
                    )
                    Text(entry.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(entry.valueText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        percent,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        // A fixed width keeps the shares lined up whatever their digits.
                        modifier = Modifier.widthIn(min = 44.dp)
                    )
                }
            }
        }
    }
}

private val BarShape = RoundedCornerShape(4.dp)
