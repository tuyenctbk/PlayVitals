package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.system.DailyWarmupState
import com.example.system.WarmupGrade
import com.example.ui.theme.*
import com.example.viewmodel.ReflexDrillType
import java.util.Locale

@Composable
fun DailyWarmupCard(
    state: DailyWarmupState,
    activeDrill: ReflexDrillType,
    isDrillInProgress: Boolean,
    onStartOrAdvanceWarmup: (ReflexDrillType) -> Unit,
    onSelectDrillStep: (ReflexDrillType) -> Unit,
    onExitGuidedMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep the arena unobstructed while a timed drill is actively running
    if (isDrillInProgress) {
        if (state.isGuidedModeActive) {
            GuidedWarmupActiveBanner(
                state = state,
                activeDrill = activeDrill,
                onExitGuidedMode = onExitGuidedMode,
                modifier = modifier
            )
        }
        return
    }

    val isComplete = state.isTodayComplete
    val accent = when {
        isComplete -> AdaptivePositive
        state.currentStreakDays > 0 -> WarningOrange
        else -> AdaptiveCyan
    }
    val progressFraction by animateFloatAsState(
        targetValue = state.completedCount / 3f,
        label = "warmup_progress"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = HighDensityCard,
        border = BorderStroke(1.dp, accent.copy(alpha = if (isComplete) 0.55f else 0.38f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_warmup_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = if (isComplete) Icons.Default.EmojiEvents else Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.warmup_daily_title),
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.7.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isComplete) {
                                stringResource(
                                    R.string.warmup_complete_grade_fmt,
                                    state.warmupGrade?.name ?: WarmupGrade.B.name
                                )
                            } else {
                                stringResource(R.string.warmup_progress_fmt, state.completedCount, 3)
                            },
                            color = if (isComplete) AdaptivePositive else TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                // Streak Badge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (state.currentStreakDays > 0) WarningOrange.copy(alpha = 0.16f) else DarkSurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (state.currentStreakDays > 0) WarningOrange.copy(alpha = 0.55f) else HighDensityBorder
                    ),
                    modifier = Modifier.testTag("warmup_streak_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (state.currentStreakDays > 0) WarningOrange else TextTertiary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = stringResource(R.string.warmup_streak_days_fmt, state.currentStreakDays),
                            color = if (state.currentStreakDays > 0) WarningOrange else TextSecondary,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(HighDensityBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(4.dp))
                        .background(accent)
                )
            }

            // 3-step pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WarmupStepPill(
                    label = stringResource(R.string.reflex_tab_reaction_short),
                    scoreText = state.reactionBestTodayMs?.let { stringResource(R.string.unit_ms_fmt, it.toInt()) },
                    completed = state.reactionDone,
                    isActive = activeDrill == ReflexDrillType.REACTION_SPEED,
                    onClick = { onSelectDrillStep(ReflexDrillType.REACTION_SPEED) },
                    modifier = Modifier.weight(1f)
                )
                WarmupStepPill(
                    label = stringResource(R.string.reflex_tab_blitz_short),
                    scoreText = state.blitzBestTodayMs?.let {
                        stringResource(
                            R.string.unit_seconds_compact_fmt,
                            String.format(Locale.getDefault(), "%.2f", it / 1000f)
                        )
                    },
                    completed = state.blitzDone,
                    isActive = activeDrill == ReflexDrillType.TARGET_BLITZ,
                    onClick = { onSelectDrillStep(ReflexDrillType.TARGET_BLITZ) },
                    modifier = Modifier.weight(1f)
                )
                WarmupStepPill(
                    label = stringResource(R.string.drill_gridshot_tab),
                    scoreText = state.gridshotBestTodayMs?.let { stringResource(R.string.unit_ms_fmt, it.toInt()) },
                    completed = state.gridshotDone,
                    isActive = activeDrill == ReflexDrillType.GRIDSHOT_PRECISION,
                    onClick = { onSelectDrillStep(ReflexDrillType.GRIDSHOT_PRECISION) },
                    modifier = Modifier.weight(1f)
                )
            }

            // CTA button row when not complete, or best streak footer when complete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.warmup_best_streak_fmt, state.bestStreakDays),
                    color = TextTertiary,
                    fontFamily = TelemetryMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )

                val nextDrill = state.nextDrill
                if (nextDrill != null) {
                    val nextLabel = when (nextDrill) {
                        ReflexDrillType.REACTION_SPEED -> stringResource(R.string.reflex_tab_reaction_short)
                        ReflexDrillType.TARGET_BLITZ -> stringResource(R.string.reflex_tab_blitz_short)
                        ReflexDrillType.GRIDSHOT_PRECISION -> stringResource(R.string.drill_gridshot_tab)
                        ReflexDrillType.TARGET_TRACKING -> stringResource(R.string.drill_tracking_tab)
                    }
                    Button(
                        onClick = { onStartOrAdvanceWarmup(nextDrill) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent.copy(alpha = 0.18f),
                            contentColor = accent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 36.dp)
                            .testTag("warmup_cta_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (state.completedCount == 0) {
                                stringResource(R.string.warmup_btn_start)
                            } else {
                                stringResource(R.string.warmup_btn_next_fmt, nextLabel)
                            },
                            fontFamily = DisplayFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.warmup_done_today),
                        color = AdaptivePositive,
                        fontFamily = DisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun WarmupStepPill(
    label: String,
    scoreText: String?,
    completed: Boolean,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        completed -> AdaptivePositive.copy(alpha = 0.65f)
        isActive -> AdaptiveCyan.copy(alpha = 0.7f)
        else -> HighDensityBorder
    }
    val bgColor = when {
        completed -> AdaptivePositive.copy(alpha = 0.12f)
        isActive -> AdaptiveCyan.copy(alpha = 0.10f)
        else -> HighDensityCardElevated
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = if (completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (completed) AdaptivePositive else if (isActive) AdaptiveCyan else TextTertiary,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = label,
                    color = if (completed || isActive) TextPrimary else TextSecondary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (scoreText != null) {
                    Text(
                        text = scoreText,
                        color = AdaptivePositive,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun GuidedWarmupActiveBanner(
    state: DailyWarmupState,
    activeDrill: ReflexDrillType,
    onExitGuidedMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stepIndex = when (activeDrill) {
        ReflexDrillType.REACTION_SPEED -> 1
        ReflexDrillType.TARGET_BLITZ -> 2
        ReflexDrillType.GRIDSHOT_PRECISION -> 3
        ReflexDrillType.TARGET_TRACKING -> 3
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = AdaptiveCyan.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, AdaptiveCyan.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("guided_warmup_active_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Default.LocalFireDepartment,
                    contentDescription = null,
                    tint = AdaptiveCyan,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.warmup_guided_step_fmt, stepIndex, 3, state.completedCount),
                    color = AdaptiveCyan,
                    fontFamily = DisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onExitGuidedMode) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.warmup_exit_guided_cd),
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
