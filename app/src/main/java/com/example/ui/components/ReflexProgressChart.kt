package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ReflexScore
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Interactive reaction-time progression chart backed by Room ReflexScore records.
 * Plots chronological attempts left-to-right with Personal Best & Average guides
 * and touch/drag scrubbing for inspecting individual attempts.
 */
@Composable
fun ReflexProgressChart(
    scores: List<ReflexScore>,
    isSecondsFormat: Boolean = false,
    isTrackingPct: Boolean = false,
    modifier: Modifier = Modifier
) {
    // Chronological order (oldest -> newest) for intuitive progression left-to-right
    val orderedScores = remember(scores) { scores.reversed() }
    var selectedIndex by remember(orderedScores.size) {
        mutableStateOf(if (orderedScores.isNotEmpty()) orderedScores.lastIndex else null)
    }

    val revealProgress = remember { Animatable(0f) }
    LaunchedEffect(orderedScores.size, orderedScores.lastOrNull()?.id) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
    }

    val lineColor = AdaptivePositive
    val accentColor = AdaptiveAccent
    val gridColor = ChartGridLine

    val secUnitFmt = stringResource(R.string.unit_seconds_compact_fmt)
    val msUnitFmt = stringResource(R.string.unit_ms_compact_fmt)
    val pctUnitFmt = stringResource(R.string.tracking_result_pct_fmt)
    val metricValue: (ReflexScore) -> Long = { score ->
        if (isTrackingPct) score.accuracyPercent.roundToInt().coerceIn(0, 100).toLong() else score.scoreValueMs
    }
    val formatValue: (Long) -> String = { v ->
        when {
            isTrackingPct -> String.format(Locale.getDefault(), pctUnitFmt, v.toInt())
            isSecondsFormat -> String.format(Locale.getDefault(), secUnitFmt, String.format(Locale.getDefault(), "%.2f", v / 1000f))
            else -> String.format(Locale.getDefault(), msUnitFmt, v)
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = HighDensityCard,
        border = BorderStroke(1.dp, HighDensityBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.reaction_trend_title_fmt, orderedScores.size),
                    color = TextSecondary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )

                val inspected = selectedIndex?.let { orderedScores.getOrNull(it) }
                if (inspected != null) {
                    val dateLabel = remember(inspected.timestamp) {
                        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(inspected.timestamp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formatValue(metricValue(inspected)),
                            color = lineColor,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = dateLabel,
                            color = TextTertiary,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (orderedScores.size < 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(
                            if (orderedScores.isEmpty()) R.string.reflex_chart_empty else R.string.reflex_chart_need_one
                        ),
                        color = TextTertiary,
                        fontSize = 12.sp
                    )
                }
            } else {
                val values = orderedScores.map(metricValue)
                val minMs = values.min()
                val maxMs = values.max()
                val avgMs = values.average().roundToInt().toLong()
                val bestVal = if (isTrackingPct) maxMs else minMs
                val paddingRange = ((maxMs - minMs) * 0.18f).coerceAtLeast(
                    when {
                        isTrackingPct -> 8f
                        isSecondsFormat -> 200f
                        else -> 20f
                    }
                )
                val yMin = (minMs - paddingRange).coerceAtLeast(0f)
                val yMax = (maxMs + paddingRange).let { if (isTrackingPct) it.coerceAtMost(100f) else it }.coerceAtLeast(yMin + 10f)
                val ySpan = (yMax - yMin).coerceAtLeast(1f)

                Box(modifier = Modifier.fillMaxWidth()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .pointerInput(orderedScores) {
                                detectTapGestures { tapOffset ->
                                    val idx = ((tapOffset.x / size.width.coerceAtLeast(1)) * (orderedScores.size - 1))
                                        .roundToInt()
                                        .coerceIn(0, orderedScores.lastIndex)
                                    selectedIndex = idx
                                }
                            }
                            .pointerInput(orderedScores) {
                                detectHorizontalDragGestures { change, _ ->
                                    val idx = ((change.position.x / size.width.coerceAtLeast(1)) * (orderedScores.size - 1))
                                        .roundToInt()
                                        .coerceIn(0, orderedScores.lastIndex)
                                    selectedIndex = idx
                                }
                            }
                    ) {
                        val w = size.width
                        val h = size.height
                        val topPad = 14.dp.toPx()
                        val bottomPad = 14.dp.toPx()
                        val plotH = (h - topPad - bottomPad).coerceAtLeast(1f)

                        fun yFor(ms: Float): Float {
                            val norm = ((ms - yMin) / ySpan).coerceIn(0f, 1f)
                            // Lower ms = closer to bottom; higher ms = higher on chart
                            return topPad + plotH * (1f - norm)
                        }

                        // Horizontal grid guides
                        for (step in 0..3) {
                            val gy = topPad + (plotH / 3f) * step
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, gy),
                                end = Offset(w, gy),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        // Dashed Average reference line
                        val avgY = yFor(avgMs.toFloat())
                        drawLine(
                            color = accentColor.copy(alpha = 0.45f),
                            start = Offset(0f, avgY),
                            end = Offset(w, avgY),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )

                        // Compute data points
                        val stepX = w / (orderedScores.size - 1).coerceAtLeast(1)
                        val points = orderedScores.mapIndexed { i, score ->
                            Offset(i * stepX, yFor(metricValue(score).toFloat()))
                        }

                        // Build smooth cubic Bézier path
                        val linePath = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 0 until points.lastIndex) {
                                val p0 = points[i]
                                val p1 = points[i + 1]
                                val midX = (p0.x + p1.x) / 2f
                                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                            }
                        }

                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(points.last().x, h)
                            lineTo(points.first().x, h)
                            close()
                        }

                        clipRect(right = w * revealProgress.value) {
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        lineColor.copy(alpha = 0.28f),
                                        lineColor.copy(alpha = 0.02f)
                                    ),
                                    startY = topPad,
                                    endY = h
                                )
                            )

                            drawPath(
                                path = linePath,
                                color = lineColor,
                                style = Stroke(
                                    width = 2.4.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )

                            points.forEachIndexed { idx, pt ->
                                val isBest = metricValue(orderedScores[idx]) == bestVal
                                val isSelected = idx == selectedIndex
                                if (isSelected) {
                                    drawLine(
                                        color = lineColor.copy(alpha = 0.35f),
                                        start = Offset(pt.x, topPad),
                                        end = Offset(pt.x, h - bottomPad),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                    drawCircle(
                                        color = lineColor.copy(alpha = 0.25f),
                                        radius = 9.dp.toPx(),
                                        center = pt
                                    )
                                }
                                drawCircle(
                                    color = if (isBest) WarningOrange else lineColor,
                                    radius = if (isSelected || isBest) 4.5.dp.toPx() else 2.8.dp.toPx(),
                                    center = pt
                                )
                                if (isSelected) {
                                    drawCircle(
                                        color = Color.White,
                                        radius = 2.dp.toPx(),
                                        center = pt
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Legend & Min/Avg/Max axis footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(WarningOrange)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.chart_best_fmt, formatValue(bestVal)),
                            color = TextSecondary,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 10.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(2.dp)
                                .background(accentColor.copy(alpha = 0.7f))
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.chart_avg_fmt, formatValue(avgMs)),
                            color = TextSecondary,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 10.sp
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.chart_peak_fmt,
                            formatValue(if (isTrackingPct) minMs else maxMs)
                        ),
                        color = TextTertiary,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}
