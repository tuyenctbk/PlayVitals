package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.system.LiveDeviceStats
import com.example.system.ThermalBatteryAnalyzer
import com.example.system.ThermalTrend
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun ThermalCooldownCard(
    liveStats: LiveDeviceStats,
    modifier: Modifier = Modifier
) {
    val summary = remember(
        liveStats.thermalSamples,
        liveStats.batteryTempC,
        liveStats.batteryLevel,
        liveStats.isCharging
    ) {
        ThermalBatteryAnalyzer.analyze(
            samples = liveStats.thermalSamples,
            currentTempC = liveStats.batteryTempC,
            currentBatteryLevel = liveStats.batteryLevel,
            isCharging = liveStats.isCharging
        )
    }

    val isHot = summary.currentTempC >= ThermalBatteryAnalyzer.HOT_THRESHOLD_C
    val isWarm = summary.currentTempC > ThermalBatteryAnalyzer.WARM_THRESHOLD_C
    val accent = when {
        !summary.hasValidTemp -> TextSecondary
        isHot -> CriticalRed
        isWarm -> WarningOrange
        summary.trend == ThermalTrend.COOLING -> AdaptiveCyan
        else -> AdaptivePositive
    }
    val trendText = when (summary.trend) {
        ThermalTrend.COOLING -> stringResource(R.string.thermal_trend_cooling)
        ThermalTrend.HEATING -> stringResource(R.string.thermal_trend_heating)
        ThermalTrend.STEADY -> stringResource(R.string.thermal_trend_steady)
        ThermalTrend.SAMPLING -> stringResource(R.string.thermal_trend_sampling)
    }
    val unavailable = stringResource(R.string.val_unavailable)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, if (isWarm) accent.copy(alpha = 0.55f) else DarkBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("thermal_cooldown_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Thermostat,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.thermal_monitor_title),
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (liveStats.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                                contentDescription = null,
                                tint = if (liveStats.isCharging) AdaptivePositive else TextTertiary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${liveStats.batteryLevel}% • $trendText",
                                color = TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Text(
                    text = if (summary.hasValidTemp) {
                        String.format(Locale.getDefault(), "%.1f°C", summary.currentTempC)
                    } else unavailable,
                    color = accent,
                    fontFamily = TelemetryMonoFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Live Sparkline Chart
            val chartSamples = summary.samples
            if (chartSamples.size >= 2) {
                val dotInnerColor = DarkSurface
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(HighDensityCardElevated)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val minPlot = minOf(
                            chartSamples.minOf { it.tempC } - 1f,
                            ThermalBatteryAnalyzer.TARGET_COOL_TEMP_C - 1f
                        )
                        val maxPlot = maxOf(
                            chartSamples.maxOf { it.tempC } + 1f,
                            ThermalBatteryAnalyzer.WARM_THRESHOLD_C + 2f
                        )
                        val span = (maxPlot - minPlot).coerceAtLeast(2f)

                        fun yForTemp(temp: Float): Float {
                            val norm = ((temp - minPlot) / span).coerceIn(0f, 1f)
                            return size.height * (1f - norm)
                        }

                        // Dashed 38°C warm threshold line
                        val warmY = yForTemp(ThermalBatteryAnalyzer.WARM_THRESHOLD_C)
                        drawLine(
                            color = WarningOrange.copy(alpha = 0.45f),
                            start = Offset(0f, warmY),
                            end = Offset(size.width, warmY),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                        )

                        val linePath = Path()
                        val fillPath = Path()
                        val lastIdx = (chartSamples.size - 1).coerceAtLeast(1)

                        chartSamples.forEachIndexed { idx, sample ->
                            val x = (idx.toFloat() / lastIdx) * size.width
                            val y = yForTemp(sample.tempC)
                            if (idx == 0) {
                                linePath.moveTo(x, y)
                                fillPath.moveTo(x, size.height)
                                fillPath.lineTo(x, y)
                            } else {
                                linePath.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                            if (idx == lastIdx) {
                                fillPath.lineTo(x, size.height)
                                fillPath.close()
                            }
                        }

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(accent.copy(alpha = 0.30f), Color.Transparent)
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = accent,
                            style = Stroke(
                                width = 2.2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        val lastY = yForTemp(chartSamples.last().tempC)
                        drawCircle(
                            color = accent,
                            radius = 4.dp.toPx(),
                            center = Offset(size.width, lastY)
                        )
                        drawCircle(
                            color = dotInnerColor,
                            radius = 2.dp.toPx(),
                            center = Offset(size.width, lastY)
                        )
                    }
                    Text(
                        text = stringResource(R.string.thermal_warm_line_label),
                        color = WarningOrange.copy(alpha = 0.8f),
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = HighDensityCardElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            if (summary.hasValidTemp) R.string.thermal_chart_collecting
                            else R.string.temp_unavailable_desc
                        ),
                        color = TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                    )
                }
            }

            // 3 compact telemetry metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val rateLabel = summary.tempRatePerMin?.let { rate ->
                    val sign = if (rate > 0.05f) "+" else ""
                    stringResource(
                        R.string.thermal_rate_fmt,
                        "$sign${String.format(Locale.getDefault(), "%.2f", rate)}"
                    )
                } ?: stringResource(R.string.thermal_measuring)

                val rangeLabel = if (summary.hasValidTemp) {
                    "${String.format(Locale.getDefault(), "%.1f", summary.minTempC)}–${
                        String.format(Locale.getDefault(), "%.1f", summary.maxTempC)
                    }°"
                } else unavailable

                val runtimeLabel = when {
                    summary.isCharging -> stringResource(R.string.thermal_charging_label)
                    summary.estimatedMinutesRemaining != null -> {
                        val mins = summary.estimatedMinutesRemaining
                        if (mins >= 60) {
                            stringResource(R.string.unit_hours_minutes_fmt, mins / 60, mins % 60)
                        } else {
                            stringResource(R.string.unit_minutes_fmt, mins)
                        }
                    }
                    else -> stringResource(R.string.thermal_measuring)
                }

                ThermalStatTile(
                    label = stringResource(R.string.thermal_metric_rate),
                    value = rateLabel,
                    valueColor = accent,
                    modifier = Modifier.weight(1f)
                )
                ThermalStatTile(
                    label = stringResource(R.string.thermal_metric_range),
                    value = rangeLabel,
                    valueColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                ThermalStatTile(
                    label = stringResource(R.string.thermal_metric_runtime),
                    value = runtimeLabel,
                    valueColor = if (summary.isCharging) AdaptivePositive else AdaptiveCyan,
                    modifier = Modifier.weight(1f)
                )
            }

            // Optional cooldown ETA or drain rate note
            val footerMessage = when {
                summary.cooldownMinutesToTarget != null -> stringResource(
                    R.string.thermal_cooldown_eta_fmt,
                    summary.cooldownMinutesToTarget
                )
                summary.drainRatePercentPerHour != null -> stringResource(
                    R.string.thermal_drain_rate_fmt,
                    String.format(Locale.getDefault(), "%.1f", summary.drainRatePercentPerHour)
                )
                isWarm -> stringResource(R.string.temp_warm_desc)
                summary.hasValidTemp -> stringResource(R.string.temp_cool_desc)
                else -> stringResource(R.string.temp_unavailable_desc)
            }
            Text(
                text = footerMessage,
                color = if (isWarm) WarningOrange else TextSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun ThermalStatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(HighDensityCardElevated)
            .padding(horizontal = 6.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = TextTertiary,
            fontFamily = DisplayFontFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = valueColor,
            fontFamily = TelemetryMonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}
