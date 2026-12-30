package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.system.TrackingDrillState
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun TrackingDrillContent(
    state: TrackingDrillState,
    isNewPersonalBest: Boolean,
    bestAccuracyPercent: Int?,
    avgAccuracyPercent: Int?,
    attemptCount: Int,
    onStart: () -> Unit,
    onPointerUpdate: (isDown: Boolean, normX: Float, normY: Float) -> Unit,
    onOpenProgress: () -> Unit,
    footerStatsContent: @Composable (bestValue: String, avgValue: String, runsValue: String, onClick: () -> Unit) -> Unit
) {
    val latestOnPointerUpdate by rememberUpdatedState(onPointerUpdate)
    val lockRingScale by animateFloatAsState(
        targetValue = if (state.isOnTarget) 1.14f else 0.96f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "tracking_lock_ring_scale"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Live Drill Status Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.tracking_accuracy_fmt, state.liveAccuracyPercent),
                    color = when {
                        !state.isActive && state.totalTicks == 0 -> TextPrimary
                        state.liveAccuracyPercent >= 75 -> AdaptivePositive
                        state.liveAccuracyPercent >= 50 -> WarningAmber
                        else -> CriticalRed
                    },
                    fontFamily = TelemetryMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(
                        R.string.tracking_streak_fmt,
                        String.format(Locale.getDefault(), "%.1f", state.bestHoldStreakMs / 1000f)
                    ),
                    color = AdaptiveCyan,
                    fontFamily = TelemetryMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = stringResource(
                    R.string.unit_seconds_fmt,
                    String.format(Locale.getDefault(), "%.1f", state.timeRemainingMs / 1000f)
                ),
                color = if (state.isActive && state.timeRemainingMs <= 5000L) WarningOrange else AdaptivePositive,
                fontFamily = TelemetryMonoFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive Moving-Target Tracking Arena
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(HighDensityCard)
                .border(
                    width = if (state.isActive && state.isOnTarget) 2.dp else 1.dp,
                    color = when {
                        state.isActive && state.isOnTarget -> StatusGreen
                        state.isActive && state.isPointerActive -> AdaptiveCyan.copy(alpha = 0.7f)
                        else -> HighDensityBorder
                    },
                    shape = RoundedCornerShape(20.dp)
                )
                .pointerInput(state.isActive) {
                    if (!state.isActive) return@pointerInput
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: continue
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val normX = (change.position.x / w).coerceIn(0f, 1f)
                            val normY = (change.position.y / h).coerceIn(0f, 1f)
                            val isDown = change.pressed &&
                                event.type != PointerEventType.Release &&
                                event.type != PointerEventType.Exit
                            latestOnPointerUpdate(isDown, normX, normY)
                            if (change.pressed) {
                                change.consume()
                            }
                        }
                    }
                }
                .testTag("tracking_arena")
        ) {
            if (!state.isActive && state.lastAccuracyPercent == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(AdaptiveCyan.copy(alpha = 0.16f))
                            .border(1.5.dp, AdaptiveCyan.copy(alpha = 0.55f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrackChanges,
                            contentDescription = null,
                            tint = AdaptiveCyan,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.tracking_title),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.tracking_desc),
                        color = TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onStart,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusGreen,
                            contentColor = Color(0xFF003816)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("start_tracking_button")
                    ) {
                        Text(
                            text = stringResource(R.string.tracking_btn_start),
                            fontFamily = DisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            } else if (!state.isActive && state.lastAccuracyPercent != null) {
                val acc = state.lastAccuracyPercent
                val rankRes = when {
                    acc >= 85 -> R.string.rank_legendary_aim
                    acc >= 70 -> R.string.rank_pro_accuracy
                    else -> R.string.rank_solid_drill
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (isNewPersonalBest) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = WarningOrange.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, WarningOrange),
                            modifier = Modifier.padding(bottom = 10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.new_personal_best),
                                color = WarningOrange,
                                fontFamily = DisplayFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.drill_complete),
                        color = AdaptivePositive,
                        fontFamily = DisplayFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.tracking_result_pct_fmt, acc),
                        color = TextPrimary,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(rankRes),
                        color = AdaptiveAccent,
                        fontFamily = DisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            R.string.tracking_streak_best_fmt,
                            String.format(Locale.getDefault(), "%.1f", (state.lastBestStreakMs ?: 0L) / 1000f)
                        ),
                        color = TextSecondary,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onStart,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusGreen,
                            contentColor = Color(0xFF003816)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.btn_play_again),
                            fontFamily = DisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                // Active moving orb canvas + hold hint
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridStep = size.width / 6f
                    var x = gridStep
                    while (x < size.width) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.04f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1f
                        )
                        x += gridStep
                    }
                    var y = gridStep
                    while (y < size.height) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.04f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                        y += gridStep
                    }

                    val center = Offset(state.targetX * size.width, state.targetY * size.height)
                    val orbColor = if (state.isOnTarget) StatusGreen else NeonCyan
                    val outerRadius = 36.dp.toPx() * lockRingScale
                    val innerRadius = 18.dp.toPx()

                    drawCircle(
                        color = orbColor.copy(alpha = if (state.isOnTarget) 0.30f else 0.16f),
                        radius = outerRadius,
                        center = center
                    )
                    drawCircle(
                        color = orbColor,
                        radius = outerRadius * 0.72f,
                        center = center,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx())
                    )
                    drawCircle(
                        color = orbColor,
                        radius = innerRadius,
                        center = center
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 4.dp.toPx(),
                        center = center
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(HighDensityCanvas.copy(alpha = 0.78f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (state.isOnTarget) R.string.tracking_locked_on else R.string.tracking_hold_hint
                        ),
                        color = if (state.isOnTarget) StatusGreen else TextSecondary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val unavailable = stringResource(R.string.val_unavailable)
        footerStatsContent(
            bestAccuracyPercent?.let { stringResource(R.string.tracking_result_pct_fmt, it) } ?: unavailable,
            avgAccuracyPercent?.let { stringResource(R.string.tracking_result_pct_fmt, it) } ?: unavailable,
            "$attemptCount",
            onOpenProgress
        )
    }
}
