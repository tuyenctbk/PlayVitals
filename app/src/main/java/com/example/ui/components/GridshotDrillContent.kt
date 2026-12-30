package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*
import com.example.viewmodel.GridshotState
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun GridshotDrillContent(
    state: GridshotState,
    isNewPersonalBest: Boolean,
    bestMsPerHit: Long?,
    avgMsPerHit: Long?,
    attemptCount: Int,
    hapticsEnabled: Boolean,
    onStart: () -> Unit,
    onTapCell: (Int) -> Boolean,
    onOpenProgress: () -> Unit,
    footerStatsContent: @Composable (bestValue: String, avgValue: String, runsValue: String, onClick: () -> Unit) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var transientMissCell by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(state.misses, state.lastMissCell) {
        val missCell = state.lastMissCell
        if (missCell != null) {
            transientMissCell = missCell
            delay(180)
            if (transientMissCell == missCell) {
                transientMissCell = null
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Live Drill Status Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.gridshot_hits_fmt, state.hits),
                    color = TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = stringResource(R.string.gridshot_accuracy_fmt, state.accuracyPercent),
                    color = if (state.accuracyPercent >= 85) AdaptivePositive else WarningAmber,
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

        // 3x3 Precision Arena
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(HighDensityCard)
                .border(1.dp, HighDensityBorder, RoundedCornerShape(20.dp))
                .padding(14.dp)
                .testTag("gridshot_arena")
        ) {
            if (!state.isActive && state.lastResultMsPerHit == null) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(AdaptiveCyan.copy(alpha = 0.18f))
                            .border(1.5.dp, AdaptiveCyan.copy(alpha = 0.55f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = null,
                            tint = AdaptiveCyan,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.gridshot_title),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.gridshot_desc),
                        color = TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 17.sp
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
                            .bounceClickScale()
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                            .testTag("start_gridshot_button")
                    ) {
                        Text(
                            text = stringResource(R.string.btn_start_gridshot),
                            fontFamily = DisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            } else if (!state.isActive && state.lastResultMsPerHit != null) {
                val totalHits = state.lastTotalHits ?: state.hits
                val accPct = (state.lastAccuracyPercent ?: 100f).roundToInt()
                val tps = String.format(Locale.getDefault(), "%.2f", totalHits / 30f)
                val gridRank = stringResource(
                    when {
                        totalHits >= 60 && accPct >= 90 -> R.string.rank_godlike_long
                        totalHits >= 45 && accPct >= 80 -> R.string.rank_pro_accuracy
                        else -> R.string.rank_solid_drill
                    }
                )
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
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
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.gridshot_pace_fmt, state.lastResultMsPerHit.toInt()),
                        color = TextPrimary,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = gridRank,
                        color = AdaptiveCyan,
                        fontFamily = DisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${stringResource(R.string.gridshot_hits_summary_fmt, totalHits, accPct)}  •  ${stringResource(R.string.gridshot_tps_fmt, tps)}",
                        color = TextSecondary,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 11.5.sp,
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
                            .bounceClickScale()
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                            .testTag("gridshot_play_again_button")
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
                // Active 3x3 Precision Grid
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .aspectRatio(1f, matchHeightConstraintsFirst = true)
                ) {
                    for (row in 0 until 3) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            for (col in 0 until 3) {
                                val cellIndex = row * 3 + col
                                val isActiveTarget = cellIndex in state.activeCells
                                val isMissFlash = transientMissCell == cellIndex
                                GridshotCell(
                                    cellIndex = cellIndex,
                                    isActiveTarget = isActiveTarget,
                                    isMissFlash = isMissFlash,
                                    onTap = {
                                        val wasHit = onTapCell(cellIndex)
                                        if (hapticsEnabled) {
                                            haptics.performHapticFeedback(
                                                if (wasHit) HapticFeedbackType.TextHandleMove
                                                else HapticFeedbackType.LongPress
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val unavailable = stringResource(R.string.val_unavailable)
        footerStatsContent(
            bestMsPerHit?.let { stringResource(R.string.unit_ms_fmt, it.toInt()) } ?: unavailable,
            avgMsPerHit?.let { stringResource(R.string.unit_ms_fmt, it.toInt()) } ?: unavailable,
            "$attemptCount",
            onOpenProgress
        )
    }
}

@Composable
private fun GridshotCell(
    cellIndex: Int,
    isActiveTarget: Boolean,
    isMissFlash: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnTap by rememberUpdatedState(onTap)
    val cellBg by animateColorAsState(
        targetValue = when {
            isMissFlash -> CriticalRed.copy(alpha = 0.28f)
            isActiveTarget -> AdaptiveCyan.copy(alpha = 0.14f)
            else -> HighDensityCardElevated
        },
        animationSpec = tween(durationMillis = 120),
        label = "gridshot_cell_bg"
    )
    val cellBorder by animateColorAsState(
        targetValue = when {
            isMissFlash -> CriticalRed
            isActiveTarget -> AdaptiveCyan.copy(alpha = 0.7f)
            else -> HighDensityBorder
        },
        animationSpec = tween(durationMillis = 120),
        label = "gridshot_cell_border"
    )
    val orbScale by animateFloatAsState(
        targetValue = if (isActiveTarget) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "gridshot_orb_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(cellBg)
            .border(1.5.dp, cellBorder, RoundedCornerShape(16.dp))
            // Zero-lag finger DOWN detection for crisp precision esports feel
            .pointerInput(cellIndex) {
                while (true) {
                    awaitPointerEventScope {
                        awaitFirstDown(requireUnconsumed = false)
                        latestOnTap()
                    }
                }
            }
            .testTag("gridshot_cell_$cellIndex")
    ) {
        if (orbScale > 0.05f) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize(0.66f)
                    .aspectRatio(1f)
                    .graphicsLayer {
                        scaleX = orbScale
                        scaleY = orbScale
                    }
                    .clip(CircleShape)
                    .background(AdaptiveCyan)
                    .border(2.5.dp, Color.White, CircleShape)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
        }
    }
}
