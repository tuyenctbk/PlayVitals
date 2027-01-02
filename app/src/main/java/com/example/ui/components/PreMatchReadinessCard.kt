package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.HudSettings
import com.example.system.LiveDeviceStats
import com.example.system.PreMatchReadiness
import com.example.system.ReadinessGrade
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun PreMatchReadinessCard(
    liveStats: LiveDeviceStats,
    hudSettings: HudSettings,
    isBoosting: Boolean,
    onRunPingTest: () -> Unit,
    onQuickBoost: () -> Unit,
    modifier: Modifier = Modifier
) {
    val readiness = remember(liveStats, hudSettings) {
        PreMatchReadiness.evaluate(liveStats, hudSettings)
    }

    val targetGradeColor = when (readiness.grade) {
        ReadinessGrade.READY -> AdaptivePositive
        ReadinessGrade.CAUTION -> WarningAmber
        ReadinessGrade.NOT_READY -> CriticalRed
    }
    val gradeColor by animateColorAsState(
        targetValue = targetGradeColor,
        animationSpec = tween(350),
        label = "readiness_grade_color"
    )
    val animatedScore by animateIntAsState(
        targetValue = readiness.score,
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "readiness_score_num"
    )
    val animatedSweepFraction by animateFloatAsState(
        targetValue = (readiness.score / 100f).coerceIn(0f, 1f),
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "readiness_ring_sweep"
    )

    val gradeLabel = when (readiness.grade) {
        ReadinessGrade.READY -> stringResource(R.string.readiness_grade_ready)
        ReadinessGrade.CAUTION -> stringResource(R.string.readiness_grade_caution)
        ReadinessGrade.NOT_READY -> stringResource(R.string.readiness_grade_warning)
    }

    val hintText = when {
        readiness.needsCooling -> stringResource(R.string.readiness_hint_temp)
        readiness.needsBetterNetwork -> stringResource(R.string.readiness_hint_ping)
        readiness.needsRamBoost -> stringResource(R.string.readiness_hint_ram)
        readiness.isBatteryLow -> stringResource(R.string.readiness_hint_battery)
        else -> stringResource(R.string.readiness_hint_ready)
    }

    val unavailable = stringResource(R.string.val_unavailable)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(gradeColor.copy(alpha = 0.10f), HighDensityCard)
                )
            )
            .border(1.dp, gradeColor.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
            .padding(14.dp)
            .testTag("dashboard_readiness_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Box(
                        modifier = Modifier.size(46.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val ringTrack = HighDensityCardElevated
                        Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
                            val strokePx = 3.2.dp.toPx()
                            val sweep = 360f * animatedSweepFraction
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(gradeColor.copy(alpha = 0.22f), Color.Transparent)
                                ),
                                radius = size.minDimension * 0.56f
                            )
                            drawArc(
                                color = ringTrack,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                            if (sweep > 0f) {
                                drawArc(
                                    color = gradeColor.copy(alpha = 0.28f),
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = Stroke(width = strokePx * 1.7f, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = gradeColor,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                        }
                        Text(
                            text = "$animatedScore",
                            color = gradeColor,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = gradeColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.readiness_card_title),
                                color = TextSecondary,
                                fontFamily = DisplayFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                        Text(
                            text = gradeLabel,
                            color = gradeColor,
                            fontFamily = DisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                Button(
                    onClick = onRunPingTest,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdaptiveCyan.copy(alpha = 0.14f),
                        contentColor = AdaptiveCyan
                    ),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AdaptiveCyan.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .bounceClickScale()
                        .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                        .testTag("dashboard_ping_test_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.NetworkCheck,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.readiness_btn_ping_test),
                        fontFamily = DisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            // 4 Compact Live Pillar Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReadinessPillarPill(
                    label = stringResource(R.string.hud_free_ram_cap),
                    value = "${liveStats.freeRamPercent}%",
                    isAlert = readiness.needsRamBoost,
                    modifier = Modifier.weight(1f)
                )
                ReadinessPillarPill(
                    label = stringResource(R.string.temp_short),
                    value = if (liveStats.batteryTempC > 0f) {
                        String.format(Locale.getDefault(), "%.1f°C", liveStats.batteryTempC)
                    } else unavailable,
                    isAlert = readiness.needsCooling,
                    modifier = Modifier.weight(1f)
                )
                ReadinessPillarPill(
                    label = stringResource(R.string.hud_ping_label),
                    value = if (liveStats.networkLatencyMs > 0) {
                        stringResource(R.string.unit_ms_fmt, liveStats.networkLatencyMs)
                    } else unavailable,
                    isAlert = readiness.needsBetterNetwork,
                    modifier = Modifier.weight(1f)
                )
                ReadinessPillarPill(
                    label = stringResource(R.string.hud_battery_label),
                    value = if (liveStats.batteryLevel > 0) "${liveStats.batteryLevel}%" else unavailable,
                    isAlert = readiness.isBatteryLow,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = hintText,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )

                if (readiness.needsRamBoost) {
                    TextButton(
                        onClick = onQuickBoost,
                        enabled = !isBoosting,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("readiness_quick_boost_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = WarningAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = stringResource(R.string.readiness_btn_quick_boost),
                            color = WarningAmber,
                            fontFamily = DisplayFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadinessPillarPill(
    label: String,
    value: String,
    isAlert: Boolean,
    modifier: Modifier = Modifier
) {
    val dotColor = if (isAlert) WarningAmber else AdaptivePositive
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(DarkSurface)
            .border(
                1.dp,
                if (isAlert) WarningAmber.copy(alpha = 0.55f) else DarkBorder,
                RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = TextTertiary,
                fontFamily = DisplayFontFamily,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = if (isAlert) WarningAmber else TextPrimary,
            fontFamily = TelemetryMonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
