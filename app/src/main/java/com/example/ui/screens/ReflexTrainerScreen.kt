package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Vibration
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ReflexScore
import com.example.ui.components.DailyWarmupCard
import com.example.ui.components.GridshotDrillContent
import com.example.ui.components.ReflexProgressChart
import com.example.ui.components.SensitivityConverterCard
import com.example.ui.components.TouchDiagnosticsCard
import com.example.ui.components.TrackingDrillContent
import com.example.ui.theme.*
import com.example.viewmodel.PlayVitalsViewModel
import com.example.viewmodel.ReactionState
import com.example.viewmodel.ReflexDrillType
import com.example.viewmodel.TargetPosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class ReflexScreenTab {
    REACTION_SPEED,
    TARGET_BLITZ,
    GRIDSHOT_PRECISION,
    TARGET_TRACKING,
    PROGRESS
}

@Composable
fun ReflexTrainerScreen(
    viewModel: PlayVitalsViewModel,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val drillType by viewModel.reflexDrillType.collectAsStateWithLifecycle()
    val reactionState by viewModel.reactionState.collectAsStateWithLifecycle()
    val reactionResultMs by viewModel.reactionTimeResultMs.collectAsStateWithLifecycle()
    val isNewPersonalBest by viewModel.isNewPersonalBest.collectAsStateWithLifecycle()
    val bestReactionMs by viewModel.bestReactionScore.collectAsStateWithLifecycle()
    val bestBlitzMs by viewModel.bestBlitzScore.collectAsStateWithLifecycle()
    val bestGridshotMs by viewModel.bestGridshotScore.collectAsStateWithLifecycle()

    val avgReactionMs by viewModel.averageReactionScore.collectAsStateWithLifecycle()
    val avgBlitzMs by viewModel.averageBlitzScore.collectAsStateWithLifecycle()
    val avgGridshotMs by viewModel.averageGridshotScore.collectAsStateWithLifecycle()
    val bestTrackingAcc by viewModel.bestTrackingAccuracyPercent.collectAsStateWithLifecycle()
    val avgTrackingAcc by viewModel.averageTrackingAccuracyPercent.collectAsStateWithLifecycle()
    val reactionCount by viewModel.reactionAttemptCount.collectAsStateWithLifecycle()
    val blitzCount by viewModel.blitzAttemptCount.collectAsStateWithLifecycle()
    val gridshotCount by viewModel.gridshotAttemptCount.collectAsStateWithLifecycle()
    val trackingCount by viewModel.trackingAttemptCount.collectAsStateWithLifecycle()
    val reactionHistory by viewModel.reactionHistory.collectAsStateWithLifecycle()
    val blitzHistory by viewModel.blitzHistory.collectAsStateWithLifecycle()
    val gridshotHistory by viewModel.gridshotHistory.collectAsStateWithLifecycle()
    val trackingHistory by viewModel.trackingHistory.collectAsStateWithLifecycle()

    val blitzTargets by viewModel.blitzTargets.collectAsStateWithLifecycle()
    val blitzRemaining by viewModel.blitzRemainingCount.collectAsStateWithLifecycle()
    val blitzElapsedMs by viewModel.blitzTimeElapsedMs.collectAsStateWithLifecycle()
    val isBlitzActive by viewModel.isBlitzActive.collectAsStateWithLifecycle()
    val blitzFinalScore by viewModel.blitzFinalScore.collectAsStateWithLifecycle()

    val gridshotState by viewModel.gridshotState.collectAsStateWithLifecycle()
    val trackingState by viewModel.trackingState.collectAsStateWithLifecycle()
    val hapticsEnabled by viewModel.isReflexHapticsEnabled.collectAsStateWithLifecycle()
    val audioEnabled by viewModel.isReflexAudioEnabled.collectAsStateWithLifecycle()
    val dailyWarmupState by viewModel.dailyWarmupState.collectAsStateWithLifecycle()

    var activeTab by remember {
        mutableStateOf(
            when (drillType) {
                ReflexDrillType.REACTION_SPEED -> ReflexScreenTab.REACTION_SPEED
                ReflexDrillType.TARGET_BLITZ -> ReflexScreenTab.TARGET_BLITZ
                ReflexDrillType.GRIDSHOT_PRECISION -> ReflexScreenTab.GRIDSHOT_PRECISION
                ReflexDrillType.TARGET_TRACKING -> ReflexScreenTab.TARGET_TRACKING
            }
        )
    }
    var progressDrillFilter by remember { mutableStateOf(ReflexDrillType.REACTION_SPEED) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.resetReflexDrills()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.resetReflexDrills()
        }
    }

    val progressScores = when (progressDrillFilter) {
        ReflexDrillType.REACTION_SPEED -> reactionHistory
        ReflexDrillType.TARGET_BLITZ -> blitzHistory
        ReflexDrillType.GRIDSHOT_PRECISION -> gridshotHistory
        ReflexDrillType.TARGET_TRACKING -> trackingHistory
    }
    val progressBest = when (progressDrillFilter) {
        ReflexDrillType.REACTION_SPEED -> bestReactionMs
        ReflexDrillType.TARGET_BLITZ -> bestBlitzMs
        ReflexDrillType.GRIDSHOT_PRECISION -> bestGridshotMs
        ReflexDrillType.TARGET_TRACKING -> bestTrackingAcc?.toLong()
    }
    val progressAvg = when (progressDrillFilter) {
        ReflexDrillType.REACTION_SPEED -> avgReactionMs
        ReflexDrillType.TARGET_BLITZ -> avgBlitzMs
        ReflexDrillType.GRIDSHOT_PRECISION -> avgGridshotMs
        ReflexDrillType.TARGET_TRACKING -> avgTrackingAcc?.toLong()
    }
    val progressCount = when (progressDrillFilter) {
        ReflexDrillType.REACTION_SPEED -> reactionCount
        ReflexDrillType.TARGET_BLITZ -> blitzCount
        ReflexDrillType.GRIDSHOT_PRECISION -> gridshotCount
        ReflexDrillType.TARGET_TRACKING -> trackingCount
    }
    val reflexCoachSummary = remember(progressDrillFilter, progressScores, progressBest, progressAvg) {
        viewModel.getReflexCoachSummary(
            drillType = progressDrillFilter,
            scores = progressScores,
            bestMs = progressBest,
            avgMs = progressAvg
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(HighDensityCanvas)
    ) {
        val isWide = maxWidth >= 760.dp
        LaunchedEffect(isWide) {
            if (isWide && activeTab == ReflexScreenTab.PROGRESS) {
                activeTab = when (drillType) {
                    ReflexDrillType.TARGET_BLITZ -> ReflexScreenTab.TARGET_BLITZ
                    ReflexDrillType.GRIDSHOT_PRECISION -> ReflexScreenTab.GRIDSHOT_PRECISION
                    ReflexDrillType.TARGET_TRACKING -> ReflexScreenTab.TARGET_TRACKING
                    ReflexDrillType.REACTION_SPEED -> ReflexScreenTab.REACTION_SPEED
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = AdaptivePositive,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.reflex_trainer_title),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.toggleReflexAudio(!audioEnabled) },
                        modifier = Modifier
                            .tvFocusHighlight(shape = CircleShape)
                            .testTag("reflex_audio_toggle")
                    ) {
                        Icon(
                            imageVector = if (audioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = stringResource(
                                if (audioEnabled) R.string.reflex_audio_on_cd else R.string.reflex_audio_off_cd
                            ),
                            tint = if (audioEnabled) AdaptivePositive else TextTertiary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val next = !hapticsEnabled
                            viewModel.toggleReflexHaptics(next)
                            if (next) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        modifier = Modifier
                            .tvFocusHighlight(shape = CircleShape)
                            .testTag("reflex_haptics_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Vibration,
                            contentDescription = stringResource(
                                if (hapticsEnabled) R.string.reflex_haptics_on_cd else R.string.reflex_haptics_off_cd
                            ),
                            tint = if (hapticsEnabled) AdaptiveCyan else TextTertiary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Quick Room History count badge
                    val totalSaved = reactionCount + blitzCount + gridshotCount + trackingCount
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = HighDensityCard,
                        border = BorderStroke(1.dp, HighDensityBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                if (!isWide) {
                                    viewModel.resetReflexDrills()
                                    activeTab = ReflexScreenTab.PROGRESS
                                }
                            }
                            .testTag("reflex_saved_count_chip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timeline,
                                contentDescription = null,
                                tint = AdaptivePositive,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.reflex_logs_fmt, totalSaved),
                                color = TextPrimary,
                                fontFamily = TelemetryMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mode Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(HighDensityCard)
                    .border(1.dp, HighDensityBorder, RoundedCornerShape(12.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DrillTabButton(
                    title = stringResource(R.string.reflex_tab_reaction_short),
                    isSelected = activeTab == ReflexScreenTab.REACTION_SPEED,
                    onClick = {
                        activeTab = ReflexScreenTab.REACTION_SPEED
                        progressDrillFilter = ReflexDrillType.REACTION_SPEED
                        viewModel.setReflexDrillType(ReflexDrillType.REACTION_SPEED)
                    },
                    modifier = Modifier
                        .widthIn(min = 76.dp)
                        .testTag("tab_reaction_speed")
                )
                DrillTabButton(
                    title = stringResource(R.string.reflex_tab_blitz_short),
                    isSelected = activeTab == ReflexScreenTab.TARGET_BLITZ,
                    onClick = {
                        activeTab = ReflexScreenTab.TARGET_BLITZ
                        progressDrillFilter = ReflexDrillType.TARGET_BLITZ
                        viewModel.setReflexDrillType(ReflexDrillType.TARGET_BLITZ)
                    },
                    modifier = Modifier
                        .widthIn(min = 66.dp)
                        .testTag("tab_target_blitz")
                )
                DrillTabButton(
                    title = stringResource(R.string.drill_gridshot_tab),
                    isSelected = activeTab == ReflexScreenTab.GRIDSHOT_PRECISION,
                    onClick = {
                        activeTab = ReflexScreenTab.GRIDSHOT_PRECISION
                        progressDrillFilter = ReflexDrillType.GRIDSHOT_PRECISION
                        viewModel.setReflexDrillType(ReflexDrillType.GRIDSHOT_PRECISION)
                    },
                    modifier = Modifier
                        .widthIn(min = 78.dp)
                        .testTag("tab_gridshot_precision")
                )
                DrillTabButton(
                    title = stringResource(R.string.drill_tracking_tab),
                    isSelected = activeTab == ReflexScreenTab.TARGET_TRACKING,
                    onClick = {
                        activeTab = ReflexScreenTab.TARGET_TRACKING
                        progressDrillFilter = ReflexDrillType.TARGET_TRACKING
                        viewModel.setReflexDrillType(ReflexDrillType.TARGET_TRACKING)
                    },
                    modifier = Modifier
                        .widthIn(min = 78.dp)
                        .testTag("tab_target_tracking")
                )
                if (!isWide) {
                    DrillTabButton(
                        title = stringResource(R.string.tab_progress),
                        isSelected = activeTab == ReflexScreenTab.PROGRESS,
                        onClick = {
                            viewModel.resetReflexDrills()
                            activeTab = ReflexScreenTab.PROGRESS
                        },
                        modifier = Modifier
                            .widthIn(min = 78.dp)
                            .testTag("tab_reflex_progress")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val isDrillInProgress = reactionState == ReactionState.WAITING_FOR_GREEN ||
                reactionState == ReactionState.READY_TAP_NOW ||
                isBlitzActive ||
                gridshotState.isActive ||
                trackingState.isActive
            if (isWide || activeTab != ReflexScreenTab.PROGRESS) {
                DailyWarmupCard(
                    state = dailyWarmupState,
                    activeDrill = drillType,
                    isDrillInProgress = isDrillInProgress,
                    onStartOrAdvanceWarmup = { targetDrill ->
                        viewModel.startOrAdvanceGuidedWarmup(targetDrill)
                        progressDrillFilter = targetDrill
                        activeTab = when (targetDrill) {
                            ReflexDrillType.REACTION_SPEED -> ReflexScreenTab.REACTION_SPEED
                            ReflexDrillType.TARGET_BLITZ -> ReflexScreenTab.TARGET_BLITZ
                            ReflexDrillType.GRIDSHOT_PRECISION -> ReflexScreenTab.GRIDSHOT_PRECISION
                            ReflexDrillType.TARGET_TRACKING -> ReflexScreenTab.TARGET_TRACKING
                        }
                    },
                    onSelectDrillStep = { targetDrill ->
                        viewModel.setReflexDrillType(targetDrill)
                        progressDrillFilter = targetDrill
                        activeTab = when (targetDrill) {
                            ReflexDrillType.REACTION_SPEED -> ReflexScreenTab.REACTION_SPEED
                            ReflexDrillType.TARGET_BLITZ -> ReflexScreenTab.TARGET_BLITZ
                            ReflexDrillType.GRIDSHOT_PRECISION -> ReflexScreenTab.GRIDSHOT_PRECISION
                            ReflexDrillType.TARGET_TRACKING -> ReflexScreenTab.TARGET_TRACKING
                        }
                    },
                    onExitGuidedMode = { viewModel.exitGuidedWarmup() }
                )
                if (!isDrillInProgress) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SensitivityConverterCard()
                    Spacer(modifier = Modifier.height(10.dp))
                    TouchDiagnosticsCard()
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            val handleReactionTapWithHaptics: () -> Unit = {
                if (hapticsEnabled) {
                    when (reactionState) {
                        ReactionState.READY_TAP_NOW -> haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        ReactionState.WAITING_FOR_GREEN -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        else -> Unit
                    }
                }
                viewModel.handleReactionTap()
            }

            val handleBlitzHitWithHaptics: () -> Unit = {
                if (hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                viewModel.hitBlitzTarget()
            }

            if (isWide) {
                // Wide screen: Tap-to-test arena on the left, live Room Progress panel on the right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.weight(1.1f).fillMaxHeight()) {
                        when (activeTab) {
                            ReflexScreenTab.TARGET_BLITZ -> {
                                TargetBlitzDrillContent(
                                    targets = blitzTargets,
                                    remaining = blitzRemaining,
                                    elapsedMs = blitzElapsedMs,
                                    isActive = isBlitzActive,
                                    finalScore = blitzFinalScore,
                                    isNewPersonalBest = isNewPersonalBest,
                                    bestBlitzScore = bestBlitzMs,
                                    avgBlitzScore = avgBlitzMs,
                                    attemptCount = blitzCount,
                                    onStart = { viewModel.startTargetBlitzDrill() },
                                    onHitTarget = handleBlitzHitWithHaptics,
                                    onOpenProgress = { progressDrillFilter = ReflexDrillType.TARGET_BLITZ }
                                )
                            }
                            ReflexScreenTab.GRIDSHOT_PRECISION -> {
                                GridshotDrillContent(
                                    state = gridshotState,
                                    isNewPersonalBest = isNewPersonalBest,
                                    bestMsPerHit = bestGridshotMs,
                                    avgMsPerHit = avgGridshotMs,
                                    attemptCount = gridshotCount,
                                    hapticsEnabled = hapticsEnabled,
                                    onStart = { viewModel.startGridshotDrill() },
                                    onTapCell = { viewModel.tapGridshotCell(it) },
                                    onOpenProgress = { progressDrillFilter = ReflexDrillType.GRIDSHOT_PRECISION },
                                    footerStatsContent = { best, avg, runs, onClick ->
                                        ReflexCompactStatsStrip(best, avg, runs, onClick)
                                    }
                                )
                            }
                            ReflexScreenTab.TARGET_TRACKING -> {
                                TrackingDrillContent(
                                    state = trackingState,
                                    isNewPersonalBest = isNewPersonalBest,
                                    bestAccuracyPercent = bestTrackingAcc,
                                    avgAccuracyPercent = avgTrackingAcc,
                                    attemptCount = trackingCount,
                                    onStart = { viewModel.startTrackingDrill() },
                                    onPointerUpdate = { isDown, nx, ny ->
                                        viewModel.updateTrackingPointer(isDown, nx, ny)
                                    },
                                    onOpenProgress = { progressDrillFilter = ReflexDrillType.TARGET_TRACKING },
                                    footerStatsContent = { best, avg, runs, onClick ->
                                        ReflexCompactStatsStrip(best, avg, runs, onClick)
                                    }
                                )
                            }
                            else -> {
                                ReactionSpeedDrillContent(
                                    state = reactionState,
                                    resultMs = reactionResultMs,
                                    isNewPersonalBest = isNewPersonalBest,
                                    bestScore = bestReactionMs,
                                    avgScore = avgReactionMs,
                                    attemptCount = reactionCount,
                                    onTapDown = handleReactionTapWithHaptics,
                                    onOpenProgress = { progressDrillFilter = ReflexDrillType.REACTION_SPEED }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(0.95f).fillMaxHeight()) {
                        ReflexProgressContent(
                            selectedFilter = progressDrillFilter,
                            onFilterChanged = { progressDrillFilter = it },
                            scores = progressScores,
                            bestScore = progressBest,
                            avgScore = progressAvg,
                            attemptCount = progressCount,
                            coachSummary = reflexCoachSummary,
                            onDeleteScore = { viewModel.deleteReflexScore(it) },
                            onRequestClearAll = { showClearConfirmDialog = true },
                            onStartFirstTest = {
                                activeTab = when (progressDrillFilter) {
                                    ReflexDrillType.REACTION_SPEED -> ReflexScreenTab.REACTION_SPEED
                                    ReflexDrillType.TARGET_BLITZ -> ReflexScreenTab.TARGET_BLITZ
                                    ReflexDrillType.GRIDSHOT_PRECISION -> ReflexScreenTab.GRIDSHOT_PRECISION
                                    ReflexDrillType.TARGET_TRACKING -> ReflexScreenTab.TARGET_TRACKING
                                }
                                viewModel.setReflexDrillType(progressDrillFilter)
                            }
                        )
                    }
                }
            } else {
                // Compact phone layout: Full-height focus arena OR dedicated Progress tab
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    when (activeTab) {
                        ReflexScreenTab.REACTION_SPEED -> {
                            ReactionSpeedDrillContent(
                                state = reactionState,
                                resultMs = reactionResultMs,
                                isNewPersonalBest = isNewPersonalBest,
                                bestScore = bestReactionMs,
                                avgScore = avgReactionMs,
                                attemptCount = reactionCount,
                                onTapDown = handleReactionTapWithHaptics,
                                onOpenProgress = {
                                    viewModel.resetReflexDrills()
                                    progressDrillFilter = ReflexDrillType.REACTION_SPEED
                                    activeTab = ReflexScreenTab.PROGRESS
                                }
                            )
                        }
                        ReflexScreenTab.TARGET_BLITZ -> {
                            TargetBlitzDrillContent(
                                targets = blitzTargets,
                                remaining = blitzRemaining,
                                elapsedMs = blitzElapsedMs,
                                isActive = isBlitzActive,
                                finalScore = blitzFinalScore,
                                isNewPersonalBest = isNewPersonalBest,
                                bestBlitzScore = bestBlitzMs,
                                avgBlitzScore = avgBlitzMs,
                                attemptCount = blitzCount,
                                onStart = { viewModel.startTargetBlitzDrill() },
                                onHitTarget = handleBlitzHitWithHaptics,
                                onOpenProgress = {
                                    viewModel.resetReflexDrills()
                                    progressDrillFilter = ReflexDrillType.TARGET_BLITZ
                                    activeTab = ReflexScreenTab.PROGRESS
                                }
                            )
                        }
                        ReflexScreenTab.GRIDSHOT_PRECISION -> {
                            GridshotDrillContent(
                                state = gridshotState,
                                isNewPersonalBest = isNewPersonalBest,
                                bestMsPerHit = bestGridshotMs,
                                avgMsPerHit = avgGridshotMs,
                                attemptCount = gridshotCount,
                                hapticsEnabled = hapticsEnabled,
                                onStart = { viewModel.startGridshotDrill() },
                                onTapCell = { viewModel.tapGridshotCell(it) },
                                onOpenProgress = {
                                    viewModel.resetReflexDrills()
                                    progressDrillFilter = ReflexDrillType.GRIDSHOT_PRECISION
                                    activeTab = ReflexScreenTab.PROGRESS
                                },
                                footerStatsContent = { best, avg, runs, onClick ->
                                    ReflexCompactStatsStrip(best, avg, runs, onClick)
                                }
                            )
                        }
                        ReflexScreenTab.TARGET_TRACKING -> {
                            TrackingDrillContent(
                                state = trackingState,
                                isNewPersonalBest = isNewPersonalBest,
                                bestAccuracyPercent = bestTrackingAcc,
                                avgAccuracyPercent = avgTrackingAcc,
                                attemptCount = trackingCount,
                                onStart = { viewModel.startTrackingDrill() },
                                onPointerUpdate = { isDown, nx, ny ->
                                    viewModel.updateTrackingPointer(isDown, nx, ny)
                                },
                                onOpenProgress = {
                                    viewModel.resetReflexDrills()
                                    progressDrillFilter = ReflexDrillType.TARGET_TRACKING
                                    activeTab = ReflexScreenTab.PROGRESS
                                },
                                footerStatsContent = { best, avg, runs, onClick ->
                                    ReflexCompactStatsStrip(best, avg, runs, onClick)
                                }
                            )
                        }
                        ReflexScreenTab.PROGRESS -> {
                            ReflexProgressContent(
                                selectedFilter = progressDrillFilter,
                                onFilterChanged = { progressDrillFilter = it },
                                scores = progressScores,
                                bestScore = progressBest,
                                avgScore = progressAvg,
                                attemptCount = progressCount,
                                coachSummary = reflexCoachSummary,
                                onDeleteScore = { viewModel.deleteReflexScore(it) },
                                onRequestClearAll = { showClearConfirmDialog = true },
                                onStartFirstTest = {
                                    activeTab = when (progressDrillFilter) {
                                        ReflexDrillType.REACTION_SPEED -> ReflexScreenTab.REACTION_SPEED
                                        ReflexDrillType.TARGET_BLITZ -> ReflexScreenTab.TARGET_BLITZ
                                        ReflexDrillType.GRIDSHOT_PRECISION -> ReflexScreenTab.GRIDSHOT_PRECISION
                                        ReflexDrillType.TARGET_TRACKING -> ReflexScreenTab.TARGET_TRACKING
                                    }
                                    viewModel.setReflexDrillType(progressDrillFilter)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirmDialog) {
        val label = stringResource(
            when (progressDrillFilter) {
                ReflexDrillType.REACTION_SPEED -> R.string.drill_reaction_label
                ReflexDrillType.TARGET_BLITZ -> R.string.drill_blitz_label
                ReflexDrillType.GRIDSHOT_PRECISION -> R.string.drill_gridshot_label
                ReflexDrillType.TARGET_TRACKING -> R.string.drill_tracking_label
            }
        )
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            containerColor = HighDensityCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.clear_history_title_fmt, label),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(stringResource(R.string.clear_history_msg_fmt, label))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearReflexHistory(progressDrillFilter)
                        showClearConfirmDialog = false
                    },
                    modifier = Modifier.testTag("confirm_clear_reflex_history")
                ) {
                    Text(stringResource(R.string.btn_clear), color = CriticalRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text(stringResource(R.string.btn_cancel), color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun DrillTabButton(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "tab_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else TextSecondary,
        label = "tab_fg"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .tvFocusHighlight(shape = RoundedCornerShape(9.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 6.dp)
    ) {
        Text(
            text = title,
            color = fg,
            fontFamily = DisplayFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun ReactionSpeedDrillContent(
    state: ReactionState,
    resultMs: Long?,
    isNewPersonalBest: Boolean,
    bestScore: Long?,
    avgScore: Long?,
    attemptCount: Int,
    onTapDown: () -> Unit,
    onOpenProgress: () -> Unit
) {
    val targetBgColor by animateColorAsState(
        targetValue = when (state) {
            ReactionState.IDLE -> HighDensityCard
            ReactionState.WAITING_FOR_GREEN -> Color(0xFF8B1D24)
            ReactionState.READY_TAP_NOW -> StatusGreen
            ReactionState.EARLY_TAP -> Color(0xFFB91C1C)
            ReactionState.RESULT -> HighDensityCard
        },
        animationSpec = tween(durationMillis = if (state == ReactionState.READY_TAP_NOW) 35 else 220),
        label = "reactionBg"
    )

    val pulseTransition = rememberInfiniteTransition(label = "wait_pulse")
    val waitRingScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wait_ring_scale"
    )

    val resultPopScale = remember(state, resultMs) { Animatable(0.7f) }
    LaunchedEffect(state, resultMs) {
        if (state == ReactionState.RESULT) {
            resultPopScale.snapTo(0.7f)
            resultPopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    val latestOnTap by rememberUpdatedState(onTapDown)

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(targetBgColor)
                .border(
                    1.5.dp,
                    if (state == ReactionState.READY_TAP_NOW) Color.White else HighDensityBorder,
                    RoundedCornerShape(20.dp)
                )
                // Fire immediately on finger DOWN for true zero-lag esports reaction measurement
                .pointerInput(Unit) {
                    while (true) {
                        awaitPointerEventScope {
                            awaitFirstDown(requireUnconsumed = false)
                            latestOnTap()
                        }
                    }
                }
                .onKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && (
                            event.key == Key.DirectionCenter ||
                            event.key == Key.Enter ||
                            event.key == Key.NumPadEnter ||
                            event.key == Key.Spacebar
                        )
                    ) {
                        latestOnTap()
                        true
                    } else {
                        false
                    }
                }
                .tvFocusHighlight(shape = RoundedCornerShape(20.dp), addFocusTarget = true)
                .padding(24.dp)
                .testTag("reaction_tap_area")
        ) {
            when (state) {
                ReactionState.IDLE -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(AccentPurple.copy(alpha = 0.2f))
                                .border(1.5.dp, AccentLavender.copy(alpha = 0.5f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = AdaptiveAccent,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.tap_to_start),
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.reaction_instruction),
                            color = TextSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                ReactionState.WAITING_FOR_GREEN -> {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(130.dp)
                                .graphicsLayer {
                                    scaleX = waitRingScale
                                    scaleY = waitRingScale
                                }
                                .alpha(0.25f)
                                .clip(CircleShape)
                                .border(2.dp, Color.White, CircleShape)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.wait_for_green),
                                color = Color.White,
                                fontFamily = DisplayFontFamily,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.dont_tap_yet),
                                color = Color(0xFFFFCDD2),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
                ReactionState.READY_TAP_NOW -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.tap_now),
                            color = Color(0xFF003816),
                            fontFamily = DisplayFontFamily,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.5.sp
                        )
                    }
                }
                ReactionState.EARLY_TAP -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.too_early),
                            color = Color.White,
                            fontFamily = DisplayFontFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.tapped_before_green),
                            color = Color(0xFFFFCDD2),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                ReactionState.RESULT -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.graphicsLayer {
                            scaleX = resultPopScale.value
                            scaleY = resultPopScale.value
                        }
                    ) {
                        AnimatedVisibility(
                            visible = isNewPersonalBest,
                            enter = scaleIn() + fadeIn(),
                            exit = fadeOut()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = WarningOrange.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, WarningOrange),
                                modifier = Modifier.padding(bottom = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = WarningOrange,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(R.string.new_personal_best),
                                        color = WarningOrange,
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.unit_ms_fmt, (resultMs ?: 0L).toInt()),
                            color = AdaptivePositive,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Black
                        )
                        val rank = stringResource(
                            when {
                                (resultMs ?: 0) < 200 -> R.string.rank_godlike_long
                                (resultMs ?: 0) < 250 -> R.string.rank_master_long
                                (resultMs ?: 0) < 320 -> R.string.rank_solid_long
                                else -> R.string.rank_warm_long
                            }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = rank,
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        if (avgScore != null && resultMs != null) {
                            val delta = resultMs - avgScore
                            val deltaText = when {
                                delta < 0 -> stringResource(R.string.delta_faster_fmt, abs(delta).toInt())
                                delta > 0 -> stringResource(R.string.delta_slower_fmt, delta.toInt())
                                else -> stringResource(R.string.delta_exact_avg)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(HighDensityCardElevated)
                                    .border(1.dp, HighDensityBorder, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = deltaText,
                                    color = if (delta <= 0) AdaptivePositive else TextSecondary,
                                    fontFamily = TelemetryMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.tap_anywhere_try_again),
                            color = AdaptiveAccent,
                            fontFamily = DisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Compact Room-backed stats footer strip
        val unavailable = stringResource(R.string.val_unavailable)
        ReflexCompactStatsStrip(
            bestValue = bestScore?.let { stringResource(R.string.unit_ms_fmt, it.toInt()) } ?: unavailable,
            avgValue = avgScore?.let { stringResource(R.string.unit_ms_fmt, it.toInt()) } ?: unavailable,
            runsValue = "$attemptCount",
            onClick = onOpenProgress
        )
    }
}

@Composable
private fun TargetBlitzDrillContent(
    targets: List<TargetPosition>,
    remaining: Int,
    elapsedMs: Long,
    isActive: Boolean,
    finalScore: Long?,
    isNewPersonalBest: Boolean,
    bestBlitzScore: Long?,
    avgBlitzScore: Long?,
    attemptCount: Int,
    onStart: () -> Unit,
    onHitTarget: () -> Unit,
    onOpenProgress: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Status Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.targets_remaining_fmt, remaining),
                color = TextPrimary,
                fontFamily = DisplayFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
            Text(
                text = stringResource(R.string.unit_seconds_fmt, String.format(Locale.getDefault(), "%.2f", elapsedMs / 1000f)),
                color = AdaptivePositive,
                fontFamily = TelemetryMonoFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Blitz Canvas Arena
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(HighDensityCard)
                .border(1.dp, HighDensityBorder, RoundedCornerShape(20.dp))
        ) {
            val targetDiameter = 60.dp
            val maxOffsetX = (maxWidth - targetDiameter).coerceAtLeast(1.dp)
            val maxOffsetY = (maxHeight - targetDiameter).coerceAtLeast(1.dp)

            if (!isActive && finalScore == null) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(AccentPurple.copy(alpha = 0.2f))
                            .border(1.5.dp, AccentLavender.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GpsFixed,
                            contentDescription = null,
                            tint = AdaptiveAccent,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.targets_blitz_12),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.targets_blitz_desc),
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
                            .bounceClickScale()
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                            .testTag("start_blitz_button")
                    ) {
                        Text(
                            text = stringResource(R.string.btn_start_blitz),
                            fontFamily = DisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            } else if (finalScore != null && !isActive) {
                val blitzRank = stringResource(
                    when {
                        finalScore < 4500 -> R.string.rank_legendary_aim
                        finalScore < 7000 -> R.string.rank_pro_accuracy
                        else -> R.string.rank_solid_drill
                    }
                )
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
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
                        text = stringResource(R.string.unit_seconds_fmt, String.format(Locale.getDefault(), "%.3f", finalScore / 1000f)),
                        color = TextPrimary,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = blitzRank,
                        color = AdaptiveAccent,
                        fontFamily = DisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.avg_target_time_fmt, finalScore / 12),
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
                        modifier = Modifier
                            .height(48.dp)
                            .bounceClickScale()
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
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
                targets.forEach { target ->
                    key(target.id) {
                        val popScale = remember { Animatable(0.35f) }
                        LaunchedEffect(target.id) {
                            popScale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessHigh
                                )
                            )
                        }

                        val offsetX = maxOffsetX * target.xPercent.coerceIn(0f, 1f)
                        val offsetY = maxOffsetY * target.yPercent.coerceIn(0f, 1f)

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .offset(x = offsetX, y = offsetY)
                                .size(targetDiameter)
                                .graphicsLayer {
                                    scaleX = popScale.value
                                    scaleY = popScale.value
                                }
                                .clip(CircleShape)
                                .background(StatusGreen.copy(alpha = 0.22f))
                                .border(2.dp, StatusGreen, CircleShape)
                                .pointerInput(target.id) {
                                    awaitPointerEventScope {
                                        awaitFirstDown(requireUnconsumed = false)
                                        onHitTarget()
                                    }
                                }
                                .onKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown && (
                                            event.key == Key.DirectionCenter ||
                                            event.key == Key.Enter ||
                                            event.key == Key.NumPadEnter ||
                                            event.key == Key.Spacebar
                                        )
                                    ) {
                                        onHitTarget()
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .tvFocusHighlight(shape = CircleShape, addFocusTarget = true)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(StatusGreen)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val unavailable = stringResource(R.string.val_unavailable)
        ReflexCompactStatsStrip(
            bestValue = bestBlitzScore?.let {
                stringResource(R.string.unit_seconds_compact_fmt, String.format(Locale.getDefault(), "%.2f", it / 1000f))
            } ?: unavailable,
            avgValue = avgBlitzScore?.let {
                stringResource(R.string.unit_seconds_compact_fmt, String.format(Locale.getDefault(), "%.2f", it / 1000f))
            } ?: unavailable,
            runsValue = "$attemptCount",
            onClick = onOpenProgress
        )
    }
}

@Composable
private fun ReflexCompactStatsStrip(
    bestValue: String,
    avgValue: String,
    runsValue: String,
    onClick: () -> Unit
) {
    val unavailable = stringResource(R.string.val_unavailable)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = HighDensityCard,
        border = BorderStroke(1.dp, HighDensityBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag("reflex_compact_stats_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompactStatCell(
                label = stringResource(R.string.stat_best),
                value = bestValue,
                valueColor = if (bestValue != unavailable) AdaptivePositive else TextSecondary,
                icon = Icons.Default.Star,
                iconTint = WarningOrange
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(26.dp)
                    .background(HighDensityBorder)
            )
            CompactStatCell(
                label = stringResource(R.string.stat_average),
                value = avgValue,
                valueColor = AdaptiveAccent
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(26.dp)
                    .background(HighDensityBorder)
            )
            CompactStatCell(
                label = stringResource(R.string.stat_saved),
                value = runsValue,
                valueColor = TextPrimary
            )
        }
    }
}

@Composable
private fun CompactStatCell(
    label: String,
    value: String,
    valueColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    iconTint: Color = valueColor
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = label,
                color = TextTertiary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = valueColor,
            fontFamily = TelemetryMonoFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun ReflexProgressContent(
    selectedFilter: ReflexDrillType,
    onFilterChanged: (ReflexDrillType) -> Unit,
    scores: List<ReflexScore>,
    bestScore: Long?,
    avgScore: Long?,
    attemptCount: Int,
    coachSummary: String,
    onDeleteScore: (Long) -> Unit,
    onRequestClearAll: () -> Unit,
    onStartFirstTest: () -> Unit
) {
    val isSeconds = selectedFilter == ReflexDrillType.TARGET_BLITZ
    val isTrackingPct = selectedFilter == ReflexDrillType.TARGET_TRACKING
    val secondsFmt = stringResource(R.string.unit_seconds_compact_fmt)
    val msFmt = stringResource(R.string.unit_ms_fmt)
    val pctFmt = stringResource(R.string.tracking_result_pct_fmt)
    val formatMs: (Long) -> String = { ms ->
        when {
            isTrackingPct -> String.format(Locale.getDefault(), pctFmt, ms.toInt())
            isSeconds -> String.format(Locale.getDefault(), secondsFmt, String.format(Locale.getDefault(), "%.2f", ms / 1000f))
            else -> String.format(Locale.getDefault(), msFmt, ms.toInt())
        }
    }

    // Compute progress trend comparing latest 5 attempts vs earlier attempts
    val improvementDeltaMs = remember(scores, isTrackingPct) {
        if (scores.size >= 4) {
            val recentWindow = scores.take(minOf(5, scores.size / 2))
            val earlierWindow = scores.drop(recentWindow.size)
            if (earlierWindow.isNotEmpty()) {
                val recentAvg = recentWindow.map {
                    if (isTrackingPct) it.accuracyPercent.toDouble() else it.scoreValueMs.toDouble()
                }.average()
                val earlierAvg = earlierWindow.map {
                    if (isTrackingPct) it.accuracyPercent.toDouble() else it.scoreValueMs.toDouble()
                }.average()
                (recentAvg - earlierAvg).roundToInt()
            } else null
        } else null
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("reflex_progress_list")
    ) {
        // Filter chips + Clear button
        item(key = "progress_filter_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProgressFilterPill(
                        label = stringResource(R.string.filter_reaction_short),
                        selected = selectedFilter == ReflexDrillType.REACTION_SPEED,
                        onClick = { onFilterChanged(ReflexDrillType.REACTION_SPEED) }
                    )
                    ProgressFilterPill(
                        label = stringResource(R.string.drill_blitz_label),
                        selected = selectedFilter == ReflexDrillType.TARGET_BLITZ,
                        onClick = { onFilterChanged(ReflexDrillType.TARGET_BLITZ) }
                    )
                    ProgressFilterPill(
                        label = stringResource(R.string.drill_gridshot_tab),
                        selected = selectedFilter == ReflexDrillType.GRIDSHOT_PRECISION,
                        onClick = { onFilterChanged(ReflexDrillType.GRIDSHOT_PRECISION) }
                    )
                    ProgressFilterPill(
                        label = stringResource(R.string.drill_tracking_tab),
                        selected = selectedFilter == ReflexDrillType.TARGET_TRACKING,
                        onClick = { onFilterChanged(ReflexDrillType.TARGET_TRACKING) }
                    )
                }

                if (scores.isNotEmpty()) {
                    TextButton(
                        onClick = onRequestClearAll,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("clear_reflex_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = stringResource(R.string.clear_history_cd),
                            tint = CriticalRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.btn_clear_short),
                            color = CriticalRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // KPI Summary Row
        item(key = "progress_kpi_cards") {
            val unavailable = stringResource(R.string.val_unavailable)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProgressKpiCard(
                    label = stringResource(R.string.personal_best),
                    value = bestScore?.let(formatMs) ?: unavailable,
                    accent = AdaptivePositive,
                    modifier = Modifier.weight(1f)
                )
                ProgressKpiCard(
                    label = stringResource(R.string.stat_average),
                    value = avgScore?.let(formatMs) ?: unavailable,
                    accent = AdaptiveAccent,
                    modifier = Modifier.weight(1f)
                )
                ProgressKpiCard(
                    label = stringResource(R.string.stat_attempts),
                    value = "$attemptCount",
                    accent = AdaptiveCyan,
                    modifier = Modifier.weight(0.85f)
                )
            }
        }

        // On-Device Reflex Coach Card
        item(key = "reflex_coach_card") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AdaptiveCyan.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, AdaptiveCyan.copy(alpha = 0.32f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reflex_coach_card")
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = AdaptiveCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.on_device_reflex_coach),
                            color = AdaptiveCyan,
                            fontFamily = DisplayFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = coachSummary,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        // Improvement Trend Banner (when enough Room attempts exist)
        if (improvementDeltaMs != null) {
            item(key = "improvement_trend_banner") {
                val isImproved = if (isTrackingPct) improvementDeltaMs >= 0 else improvementDeltaMs <= 0
                val trendColor = if (isImproved) AdaptivePositive else WarningAmber
                val deltaDisplay = when {
                    isTrackingPct -> stringResource(R.string.tracking_result_pct_fmt, abs(improvementDeltaMs))
                    isSeconds -> stringResource(R.string.unit_seconds_compact_fmt, String.format(Locale.getDefault(), "%.2f", abs(improvementDeltaMs) / 1000f))
                    else -> stringResource(R.string.unit_ms_fmt, abs(improvementDeltaMs))
                }
                val trendIcon = when {
                    isTrackingPct && isImproved -> Icons.AutoMirrored.Filled.TrendingUp
                    isTrackingPct && !isImproved -> Icons.AutoMirrored.Filled.TrendingDown
                    isImproved -> Icons.AutoMirrored.Filled.TrendingDown
                    else -> Icons.AutoMirrored.Filled.TrendingUp
                }
                val trendText = if (isTrackingPct) {
                    stringResource(
                        if (isImproved) R.string.trending_acc_up_fmt else R.string.trending_acc_down_fmt,
                        deltaDisplay
                    )
                } else {
                    stringResource(
                        if (isImproved) R.string.trending_faster_fmt else R.string.trending_slower_fmt,
                        deltaDisplay
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = trendColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, trendColor.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = trendIcon,
                            contentDescription = null,
                            tint = trendColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = trendText,
                            color = trendColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Interactive Room Progression Chart
        item(key = "reflex_progress_chart") {
            ReflexProgressChart(
                scores = scores,
                isSecondsFormat = isSeconds,
                isTrackingPct = isTrackingPct
            )
        }

        // Recent Attempts Section Header
        item(key = "history_section_title") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.recent_attempts_room),
                    color = TextSecondary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
        }

        if (scores.isEmpty()) {
            item(key = "reflex_empty_history") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = HighDensityCard,
                    border = BorderStroke(1.dp, HighDensityBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = AdaptiveAccent,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = stringResource(R.string.no_reflex_attempts),
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.no_reflex_attempts_desc),
                            color = TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = onStartFirstTest,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StatusGreen,
                                contentColor = Color(0xFF003816)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("start_first_reflex_test_button")
                        ) {
                            Text(
                                text = stringResource(R.string.btn_run_first_test),
                                fontFamily = DisplayFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        } else {
            itemsIndexed(scores, key = { _, item -> item.id }) { index, score ->
                val isBest = bestScore != null && if (isTrackingPct) {
                    score.accuracyPercent.roundToInt().toLong() == bestScore
                } else {
                    score.scoreValueMs == bestScore
                }
                val formattedDate = remember(score.timestamp) {
                    SimpleDateFormat("MMM d • h:mm:ss a", Locale.getDefault()).format(Date(score.timestamp))
                }
                val badgeKey = score.rankBadge.uppercase(Locale.ROOT)
                val badgeColor = when (badgeKey) {
                    "GODLIKE", "LEGENDARY" -> WarningOrange
                    "PRO", "MASTER" -> AdaptivePositive
                    "SOLID" -> AdaptiveAccent
                    else -> TextSecondary
                }
                val badgeText = stringResource(
                    when (badgeKey) {
                        "GODLIKE" -> R.string.rank_badge_godlike
                        "LEGENDARY" -> R.string.rank_badge_legendary
                        "PRO", "MASTER" -> R.string.rank_badge_pro
                        "SOLID" -> R.string.rank_badge_solid
                        else -> R.string.rank_badge_casual
                    }
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = HighDensityCard,
                    border = BorderStroke(
                        1.dp,
                        if (isBest) WarningOrange.copy(alpha = 0.55f) else HighDensityBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isBest) WarningOrange.copy(alpha = 0.16f) else HighDensityCardElevated
                                    )
                            ) {
                                if (isBest) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = stringResource(R.string.personal_best),
                                        tint = WarningOrange,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Text(
                                        text = "#${scores.size - index}",
                                        color = TextSecondary,
                                        fontFamily = TelemetryMonoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (selectedFilter == ReflexDrillType.TARGET_TRACKING) {
                                            stringResource(R.string.tracking_result_pct_fmt, score.accuracyPercent.roundToInt())
                                        } else {
                                            formatMs(score.scoreValueMs)
                                        },
                                        color = if (isBest) WarningOrange else TextPrimary,
                                        fontFamily = TelemetryMonoFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(badgeColor.copy(alpha = 0.14f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = badgeText,
                                            color = badgeColor,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (selectedFilter == ReflexDrillType.GRIDSHOT_PRECISION) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.gridshot_accuracy_fmt, score.accuracyPercent.roundToInt()),
                                            color = AdaptiveCyan,
                                            fontFamily = TelemetryMonoFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else if (selectedFilter == ReflexDrillType.TARGET_TRACKING) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(
                                                R.string.tracking_streak_best_fmt,
                                                String.format(Locale.getDefault(), "%.1f", score.scoreValueMs / 1000f)
                                            ),
                                            color = AdaptiveCyan,
                                            fontFamily = TelemetryMonoFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = formattedDate,
                                    color = TextTertiary,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        IconButton(
                            onClick = { onDeleteScore(score.id) }
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = stringResource(R.string.delete_attempt_cd),
                                tint = TextTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) AdaptivePositive.copy(alpha = 0.16f) else HighDensityCard,
        border = BorderStroke(1.dp, if (selected) AdaptivePositive else HighDensityBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            color = if (selected) AdaptivePositive else TextSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ProgressKpiCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = HighDensityCard,
        border = BorderStroke(1.dp, HighDensityBorder),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Text(
                text = label,
                color = TextTertiary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                color = accent,
                fontFamily = TelemetryMonoFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}
