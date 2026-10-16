package com.example.listadelacompra.presentation.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One stretch of a [ProgressRing]: [fraction] of the whole circle in [color]. */
data class RingSegment(val fraction: Float, val color: Color)

/**
 * A circle that fills clockwise from the top with [segments], one after the other, over a [track].
 * [content] is drawn in the middle, e.g. the count. Screen readers need a description on [modifier].
 */
@Composable
fun ProgressRing(
    segments: List<RingSegment>,
    track: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    strokeWidth: Dp = 5.dp,
    content: @Composable () -> Unit = {}
) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(inset, inset)
            drawArc(track, 0f, 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
            var start = -90f
            segments.filter { it.fraction > 0f }.forEach { segment ->
                val sweep = 360f * segment.fraction.coerceIn(0f, 1f)
                drawArc(
                    segment.color,
                    start,
                    sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(stroke, cap = if (segments.size == 1) StrokeCap.Round else StrokeCap.Butt)
                )
                start += sweep
            }
        }
        content()
    }
}

/** A [ProgressRing] with a single [color] filled to [progress] (0 to 1). */
@Composable
fun ProgressRing(
    progress: Float,
    color: Color,
    track: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    strokeWidth: Dp = 5.dp,
    content: @Composable () -> Unit = {}
) = ProgressRing(listOf(RingSegment(progress, color)), track, modifier, size, strokeWidth, content)
