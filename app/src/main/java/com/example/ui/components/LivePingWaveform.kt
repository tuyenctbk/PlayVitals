package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*

@Composable
fun LivePingWaveform(
    pingHistory: List<Int>,
    currentPingMs: Int,
    packetLossPercent: Float = 0f,
    modifier: Modifier = Modifier
) {
    val points = if (pingHistory.isEmpty()) {
        if (currentPingMs > 0) listOf(currentPingMs) else emptyList()
    } else {
        pingHistory
    }

    val minPing = if (points.isNotEmpty()) points.minOrNull() ?: currentPingMs else currentPingMs
    val maxPingVal = if (points.isNotEmpty()) points.maxOrNull() ?: currentPingMs else currentPingMs
    val avgPing = if (points.isNotEmpty()) points.sum() / points.size else currentPingMs

    val (qualityLabelRes, targetQualityColor) = when {
        currentPingMs <= 0 -> R.string.ping_quality_offline to CriticalRed
        currentPingMs <= 45 -> R.string.ping_quality_excellent to StatusGreen
        currentPingMs <= 85 -> R.string.ping_quality_good to AccentLavender
        currentPingMs <= 130 -> R.string.ping_quality_moderate to WarningOrange
        else -> R.string.ping_quality_high_jitter to CriticalRed
    }
    val qualityLabel = stringResource(qualityLabelRes)
    val unavailableText = stringResource(R.string.val_unavailable)

    val qualityColor by animateColorAsState(
        targetValue = targetQualityColor,
        animationSpec = tween(350),
        label = "ping_quality_color"
    )

    val pulseTransition = rememberInfiniteTransition(label = "ping_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ping_pulse_scale"
    )
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ping_dot_alpha"
    )

    val gridColor = ChartGridLine

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(HighDensityCard)
            .border(1.dp, HighDensityBorder, RoundedCornerShape(16.dp))
            .padding(15.dp)
    ) {
        Column {
            // Header with Quality Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(qualityColor)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = stringResource(R.string.ping_last_2min),
                        color = TextSecondary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(qualityColor.copy(alpha = 0.14f))
                            .border(1.dp, qualityColor.copy(alpha = 0.42f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = qualityLabel,
                            color = qualityColor,
                            fontFamily = DisplayFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (currentPingMs > 0) stringResource(R.string.unit_ms_fmt, currentPingMs) else unavailableText,
                        color = qualityColor,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Smooth Bézier Waveform Graph Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
            ) {
                if (points.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.measuring_network_latency),
                            color = TextTertiary,
                            fontSize = 11.sp
                        )
                    }
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val width = size.width
                        val height = size.height

                        // Horizontal grid lines (theme-aware)
                        val gridSteps = 3
                        for (i in 1..gridSteps) {
                            val y = (height / (gridSteps + 1)) * i
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val graphMin = 5f
                        val graphMax = (maxPingVal.toFloat() * 1.15f).coerceAtLeast(100f)
                        val range = (graphMax - graphMin).coerceAtLeast(1f)
                        val stepX = width / (points.size - 1).coerceAtLeast(1)

                        val coords = points.mapIndexed { index, ping ->
                            val x = if (points.size > 1) index * stepX else width / 2f
                            val normalized = ((ping - graphMin) / range).coerceIn(0f, 1f)
                            val y = height - (normalized * (height * 0.78f) + height * 0.11f)
                            Offset(x, y)
                        }

                        if (coords.size > 1) {
                            val linePath = Path().apply {
                                moveTo(coords.first().x, coords.first().y)
                                for (i in 0 until coords.lastIndex) {
                                    val p0 = coords[i]
                                    val p1 = coords[i + 1]
                                    val midX = (p0.x + p1.x) / 2f
                                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                                }
                            }

                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(coords.last().x, height)
                                lineTo(coords.first().x, height)
                                close()
                            }

                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        qualityColor.copy(alpha = 0.28f),
                                        qualityColor.copy(alpha = 0.04f),
                                        Color.Transparent
                                    )
                                )
                            )

                            drawPath(
                                path = linePath,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        AccentLavender.copy(alpha = 0.75f),
                                        qualityColor
                                    )
                                ),
                                style = Stroke(
                                    width = 2.5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }

                        // Pulsing live head dot
                        val last = coords.last()
                        drawCircle(
                            color = qualityColor.copy(alpha = 0.24f),
                            radius = (5.5f * pulseScale).dp.toPx(),
                            center = last
                        )
                        drawCircle(
                            color = qualityColor,
                            radius = 3.8.dp.toPx(),
                            center = last
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 1.7.dp.toPx(),
                            center = last
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Min / Avg / Max / Real Loss Footer
            val lossColor = when {
                packetLossPercent > 5f -> CriticalRed
                packetLossPercent > 0.5f -> WarningOrange
                else -> StatusGreen
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TelemetryStatChip(
                    label = stringResource(R.string.ping_min_label),
                    value = if (minPing > 0) stringResource(R.string.unit_ms_compact_fmt, minPing) else unavailableText,
                    valueColor = StatusGreen
                )
                TelemetryStatChip(
                    label = stringResource(R.string.ping_avg_label),
                    value = if (avgPing > 0) stringResource(R.string.unit_ms_compact_fmt, avgPing) else unavailableText,
                    valueColor = AdaptiveAccent
                )
                TelemetryStatChip(
                    label = stringResource(R.string.ping_max_label),
                    value = if (maxPingVal > 0) stringResource(R.string.unit_ms_compact_fmt, maxPingVal) else unavailableText,
                    valueColor = if (maxPingVal > 120) WarningOrange else TextPrimary
                )
                TelemetryStatChip(
                    label = stringResource(R.string.ping_loss_label),
                    value = String.format(java.util.Locale.getDefault(), "%.1f%%", packetLossPercent),
                    valueColor = lossColor
                )
            }
        }
    }
}

@Composable
private fun TelemetryStatChip(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label ",
            color = TextTertiary,
            fontFamily = DisplayFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            color = valueColor,
            fontFamily = TelemetryMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
