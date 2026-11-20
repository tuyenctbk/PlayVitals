package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.GameSession
import com.example.ui.theme.*
import kotlin.math.roundToInt

data class PerformanceTrendPoint(
    val sessionLabel: String,
    val gameTitle: String,
    val ramUsagePercent: Float,
    val batteryTempC: Float,
    val latencyMs: Int
)

@Composable
fun SessionPerformanceTrendChart(
    sessions: List<GameSession>,
    modifier: Modifier = Modifier
) {
    val points = remember(sessions) {
        sessions.take(10).reversed().mapIndexed { idx, s ->
            PerformanceTrendPoint(
                sessionLabel = "S${idx + 1}",
                gameTitle = s.gameTitle,
                ramUsagePercent = (100 - s.minFreeRamPercent).toFloat().coerceIn(0f, 100f),
                batteryTempC = if (s.peakBatteryTempC > 0f) s.peakBatteryTempC.coerceIn(15f, 60f) else 0f,
                latencyMs = s.avgLatencyMs
            )
        }
    }

    var selectedPointIndex by remember(points) {
        mutableIntStateOf(if (points.isNotEmpty()) points.size - 1 else 0)
    }
    val selectedPoint = points.getOrNull(selectedPointIndex)

    val revealProgress = remember(points) { Animatable(0f) }
    LaunchedEffect(points) {
        if (points.isNotEmpty()) {
            revealProgress.snapTo(0f)
            revealProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing)
            )
        }
    }

    val gridColor = ChartGridLine
    val indicatorLineColor = TextPrimary.copy(alpha = 0.3f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(HighDensityCard)
            .border(1.dp, HighDensityBorder, RoundedCornerShape(16.dp))
            .padding(15.dp)
    ) {
        Column {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.perf_trends),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = stringResource(R.string.perf_trends_desc),
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }

                if (points.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LegendItem(label = stringResource(R.string.trend_legend_ram), color = AccentLavender)
                        Spacer(modifier = Modifier.width(10.dp))
                        LegendItem(label = stringResource(R.string.trend_legend_temp), color = WarningOrange)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (points.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(106.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(HighDensityCardElevated)
                        .border(1.dp, HighDensityBorder, RoundedCornerShape(10.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.no_session_trends),
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.no_session_trends_desc),
                            color = TextSecondary,
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Interactive Chart Canvas (Tap or Drag to scrub)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(114.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(points) {
                                detectTapGestures { offset ->
                                    if (points.size > 1) {
                                        val stepX = size.width.toFloat() / (points.size - 1)
                                        selectedPointIndex = (offset.x / stepX).roundToInt().coerceIn(0, points.lastIndex)
                                    }
                                }
                            }
                            .pointerInput(points) {
                                detectHorizontalDragGestures { change, _ ->
                                    if (points.size > 1) {
                                        val stepX = size.width.toFloat() / (points.size - 1)
                                        selectedPointIndex = (change.position.x / stepX).roundToInt().coerceIn(0, points.lastIndex)
                                    }
                                }
                            }
                    ) {
                        val width = size.width
                        val height = size.height
                        val steps = points.size
                        val stepX = width / (steps - 1).coerceAtLeast(1)

                        // Theme-aware Grid
                        val gridLines = 3
                        for (i in 0..gridLines) {
                            val y = (height / gridLines) * i
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        // Thermal warning threshold at 38°C
                        val warnTempNorm = ((38f - 20f) / 25f).coerceIn(0f, 1f)
                        val warnY = height - (warnTempNorm * (height * 0.8f) + height * 0.1f)
                        drawLine(
                            color = CriticalRed.copy(alpha = 0.38f),
                            start = Offset(0f, warnY),
                            end = Offset(width, warnY),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        )

                        val ramCoords = points.mapIndexed { index, p ->
                            val x = if (steps > 1) index * stepX else width / 2f
                            val ramNorm = (p.ramUsagePercent / 100f).coerceIn(0f, 1f)
                            Offset(x, height - (ramNorm * (height * 0.8f) + height * 0.1f))
                        }
                        val tempCoords = points.mapIndexed { index, p ->
                            if (p.batteryTempC > 0f) {
                                val x = if (steps > 1) index * stepX else width / 2f
                                val tempNorm = ((p.batteryTempC - 20f) / 25f).coerceIn(0f, 1f)
                                Offset(x, height - (tempNorm * (height * 0.8f) + height * 0.1f))
                            } else {
                                null
                            }
                        }

                        clipRect(right = width * revealProgress.value) {
                            if (steps > 1) {
                                val ramPath = Path().apply {
                                    moveTo(ramCoords.first().x, ramCoords.first().y)
                                    for (i in 0 until ramCoords.lastIndex) {
                                        val p0 = ramCoords[i]
                                        val p1 = ramCoords[i + 1]
                                        val midX = (p0.x + p1.x) / 2f
                                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                                    }
                                }
                                drawPath(
                                    path = ramPath,
                                    color = AccentLavender,
                                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                                )

                                val validTempPts = tempCoords.filterNotNull()
                                if (validTempPts.size > 1) {
                                    val tempPath = Path().apply {
                                        moveTo(validTempPts.first().x, validTempPts.first().y)
                                        for (i in 0 until validTempPts.lastIndex) {
                                            val p0 = validTempPts[i]
                                            val p1 = validTempPts[i + 1]
                                            val midX = (p0.x + p1.x) / 2f
                                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                                        }
                                    }
                                    drawPath(
                                        path = tempPath,
                                        color = WarningOrange,
                                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                            }
                        }

                        // Data Points & Selection Highlight
                        points.forEachIndexed { index, _ ->
                            val isSelected = index == selectedPointIndex
                            val ramPt = ramCoords[index]
                            val tempPt = tempCoords[index]

                            if (isSelected) {
                                drawLine(
                                    color = indicatorLineColor,
                                    start = Offset(ramPt.x, 0f),
                                    end = Offset(ramPt.x, height),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                )
                                drawCircle(
                                    color = AccentLavender.copy(alpha = 0.25f),
                                    radius = 8.dp.toPx(),
                                    center = ramPt
                                )
                                if (tempPt != null) {
                                    drawCircle(
                                        color = WarningOrange.copy(alpha = 0.25f),
                                        radius = 8.dp.toPx(),
                                        center = tempPt
                                    )
                                }
                            }

                            drawCircle(
                                color = AccentLavender,
                                radius = if (isSelected) 4.5.dp.toPx() else 3.dp.toPx(),
                                center = ramPt
                            )
                            if (tempPt != null) {
                                drawCircle(
                                    color = WarningOrange,
                                    radius = if (isSelected) 4.5.dp.toPx() else 3.dp.toPx(),
                                    center = tempPt
                                )
                            }
                        }
                    }
                }

                if (selectedPoint != null) {
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(HighDensityCardElevated)
                            .border(1.dp, HighDensityBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${selectedPoint.sessionLabel}:",
                                color = TextPrimary,
                                fontFamily = DisplayFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.trend_ram_usage_fmt, selectedPoint.ramUsagePercent.toInt()),
                                color = AdaptiveAccent,
                                fontFamily = TelemetryMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (selectedPoint.batteryTempC > 0f) {
                                    String.format(java.util.Locale.getDefault(), "%.1f°C", selectedPoint.batteryTempC)
                                } else {
                                    stringResource(R.string.val_unavailable)
                                },
                                color = if (selectedPoint.batteryTempC > 38f) CriticalRed else WarningOrange,
                                fontFamily = TelemetryMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = if (selectedPoint.latencyMs > 0) {
                                stringResource(R.string.unit_ms_fmt, selectedPoint.latencyMs)
                            } else {
                                stringResource(R.string.val_unavailable)
                            },
                            color = StatusGreen,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = TextSecondary,
            fontFamily = DisplayFontFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
