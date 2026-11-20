package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.GameItem
import com.example.data.model.GameSession
import com.example.system.LiveDeviceStats
import com.example.ui.components.GameIconBadge
import com.example.ui.components.LivePingWaveform
import com.example.ui.components.NeonCircularGauge
import com.example.ui.components.SessionPerformanceTrendChart
import com.example.ui.theme.*
import com.example.viewmodel.ActiveScreen
import com.example.viewmodel.GameModeState
import com.example.viewmodel.PlayVitalsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private data class GameFilterChipItem(
    val key: String,
    val label: String
)

@Composable
fun DashboardScreen(
    viewModel: PlayVitalsViewModel,
    liveStats: LiveDeviceStats,
    launcherGames: List<GameItem>,
    gameModeState: GameModeState,
    bestReactionMs: Long?,
    allSessions: List<GameSession> = emptyList(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val isSimulating by viewModel.isSimulatedGamingSession.collectAsStateWithLifecycle()
    val simElapsed by viewModel.simulatedElapsedSeconds.collectAsStateWithLifecycle()
    val selectedGame by viewModel.selectedGame.collectAsStateWithLifecycle()
    val hudSettings by viewModel.hudSettings.collectAsStateWithLifecycle()

    var isBoosting by remember { mutableStateOf(false) }
    var boostFeedback by remember { mutableStateOf<String?>(null) }
    var selectedFilterKey by remember { mutableStateOf("ALL") }
    val coroutineScope = rememberCoroutineScope()

    val pulseTransition = rememberInfiniteTransition(label = "dash_live_pulse")
    val liveDotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_alpha"
    )
    val boostRotation by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "boost_spin"
    )

    val storageUsedGb = liveStats.storageUsedBytes / (1024.0 * 1024.0 * 1024.0)
    val storageTotalGb = liveStats.storageTotalBytes / (1024.0 * 1024.0 * 1024.0)

    val availableTags = remember(launcherGames) {
        launcherGames.flatMap { it.tagList }.distinct().sorted()
    }

    val allChipLabel = stringResource(R.string.filter_all_count_fmt, launcherGames.size)
    val favoritesChipLabel = stringResource(R.string.favorites)
    val filterChips = remember(availableTags, allChipLabel, favoritesChipLabel) {
        buildList {
            add(GameFilterChipItem("ALL", allChipLabel))
            add(GameFilterChipItem("FAVORITES", favoritesChipLabel))
            availableTags.forEach { tag ->
                add(GameFilterChipItem(tag, tag))
            }
        }
    }

    // Reset filter if selected tag no longer exists
    LaunchedEffect(filterChips) {
        if (filterChips.none { it.key == selectedFilterKey }) {
            selectedFilterKey = "ALL"
        }
    }

    val displayedGames = remember(launcherGames, selectedFilterKey) {
        when (selectedFilterKey) {
            "ALL" -> launcherGames
            "FAVORITES" -> launcherGames.filter { it.isFavorite }
            else -> launcherGames.filter { game -> game.tagList.contains(selectedFilterKey) }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(HighDensityCanvas)
    ) {
        val isWide = maxWidth >= 720.dp

        val performanceMetricsCard = @Composable {
            val isRamLow = liveStats.freeRamPercent in 1 until hudSettings.warnLowRamThreshold
            val ramGaugeColor = if (isRamLow) WarningOrange else StatusGreen
            val cardTopTint = ramGaugeColor.copy(alpha = 0.08f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(cardTopTint, HighDensityCard)
                        )
                    )
                    .background(HighDensityCard.copy(alpha = 0.72f))
                    .border(1.dp, HighDensityBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            val unavailable = stringResource(R.string.val_unavailable)
                            val refreshLabel = if (liveStats.screenRefreshRateHz > 0) {
                                stringResource(R.string.unit_hz_fmt, liveStats.screenRefreshRateHz)
                            } else unavailable
                            val coresLabel = if (liveStats.cpuCores > 0) {
                                stringResource(R.string.cores_count_fmt, liveStats.cpuCores)
                            } else unavailable

                            Text(
                                text = stringResource(R.string.performance_metrics_title),
                                color = TextPrimary,
                                fontFamily = DisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = stringResource(R.string.dash_specs_fmt, refreshLabel, coresLabel),
                                color = TextTertiary,
                                fontFamily = TelemetryMonoFontFamily,
                                fontSize = 10.sp
                            )
                        }

                        val modeColor by animateColorAsState(
                            targetValue = if (gameModeState.isGameModeEnabled) AdaptivePositive else TextSecondary,
                            label = "mode_badge_color"
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (gameModeState.isGameModeEnabled) AdaptivePositive.copy(alpha = 0.14f)
                                    else HighDensityCardElevated
                                )
                                .border(
                                    1.dp,
                                    if (gameModeState.isGameModeEnabled) AdaptivePositive.copy(alpha = 0.45f)
                                    else HighDensityBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { viewModel.navigateTo(ActiveScreen.GAME_MODE) }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .alpha(if (gameModeState.isGameModeEnabled) liveDotAlpha else 1f)
                                    .clip(CircleShape)
                                    .background(modeColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (gameModeState.isGameModeEnabled) R.string.game_mode_badge_on
                                    else R.string.game_mode_badge_std
                                ),
                                color = modeColor,
                                fontFamily = DisplayFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeonCircularGauge(
                            value = liveStats.freeRamPercent,
                            maxValue = 100,
                            label = stringResource(R.string.hud_free_ram_cap),
                            size = 108.dp,
                            strokeWidth = 8.5.dp,
                            primaryColor = ramGaugeColor
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            val unavailable = stringResource(R.string.val_unavailable)
                            MetricBarItem(
                                label = stringResource(R.string.storage),
                                valueText = if (storageTotalGb > 0) {
                                    stringResource(
                                        R.string.storage_usage_fmt,
                                        String.format(Locale.getDefault(), "%.0f", storageUsedGb),
                                        String.format(Locale.getDefault(), "%.0f", storageTotalGb),
                                        liveStats.storageUsedPercent
                                    )
                                } else unavailable,
                                fraction = (liveStats.storageUsedPercent / 100f).coerceIn(0f, 1f),
                                barColor = WarningOrange
                            )

                            MetricBarItem(
                                label = stringResource(R.string.dash_battery_label),
                                valueText = if (liveStats.batteryLevel > 0) {
                                    "${liveStats.batteryLevel}%${if (liveStats.isCharging) " ⚡" else ""}"
                                } else unavailable,
                                fraction = (liveStats.batteryLevel / 100f).coerceIn(0f, 1f),
                                barColor = AdaptiveAccent
                            )

                            val tempFraction = if (liveStats.batteryTempC > 0f) {
                                ((liveStats.batteryTempC - 20f) / 30f).coerceIn(0.08f, 1f)
                            } else 0f
                            val tempColor = when {
                                liveStats.batteryTempC > hudSettings.warnHighTempThreshold -> CriticalRed
                                liveStats.batteryTempC > 36f -> WarningOrange
                                else -> StatusGreen
                            }
                            MetricBarItem(
                                label = stringResource(R.string.dash_thermals_label),
                                valueText = if (liveStats.batteryTempC > 0f) {
                                    val tempText = String.format(Locale.getDefault(), "%.1f", liveStats.batteryTempC)
                                    if (liveStats.batteryTempC <= 36f) {
                                        stringResource(R.string.thermals_cool_fmt, tempText)
                                    } else {
                                        stringResource(R.string.thermals_warm_fmt, tempText)
                                    }
                                } else unavailable,
                                fraction = tempFraction,
                                barColor = tempColor
                            )
                        }
                    }
                }
            }
        }

        val actionButtonsGrid = @Composable {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardActionCard(
                        title = stringResource(R.string.dash_card_game_mode),
                        subtitle = stringResource(if (gameModeState.isGameModeEnabled) R.string.dash_card_active else R.string.dash_card_standby),
                        accentColor = if (gameModeState.isGameModeEnabled) AdaptivePositive else TextSecondary,
                        icon = Icons.Default.SportsEsports,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("game_mode_card"),
                        onClick = { viewModel.navigateTo(ActiveScreen.GAME_MODE) }
                    )
                    DashboardActionCard(
                        title = stringResource(R.string.game_insights),
                        subtitle = stringResource(R.string.dash_sessions_count_fmt, allSessions.size),
                        accentColor = AdaptiveAccent,
                        icon = Icons.Default.Analytics,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("game_insights_card"),
                        onClick = { viewModel.navigateTo(ActiveScreen.GAME_INSIGHTS) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardActionCard(
                        title = stringResource(R.string.dash_card_gfx_guide),
                        subtitle = stringResource(R.string.dash_card_ai_specs),
                        accentColor = AdaptiveCyan,
                        icon = Icons.Default.Speed,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gfx_guide_card"),
                        onClick = { viewModel.navigateTo(ActiveScreen.GFX_GUIDE) }
                    )
                    DashboardActionCard(
                        title = stringResource(R.string.dash_card_game_hud),
                        subtitle = stringResource(if (hudSettings.isHudMasterEnabled) R.string.dash_card_enabled else R.string.dash_card_off),
                        accentColor = if (hudSettings.isHudMasterEnabled) AdaptivePositive else TextSecondary,
                        icon = Icons.Default.Layers,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("game_hud_card"),
                        onClick = { viewModel.navigateTo(ActiveScreen.HUD_SETTINGS) }
                    )
                }
            }
        }

        val pingWaveform = @Composable {
            LivePingWaveform(
                pingHistory = liveStats.pingHistory,
                currentPingMs = liveStats.networkLatencyMs,
                packetLossPercent = liveStats.packetLossPercent
            )
        }

        val performanceTrend = @Composable {
            SessionPerformanceTrendChart(sessions = allSessions)
        }

        val reflexTrainerBanner = @Composable {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .bounceClickScale()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                AccentPurple.copy(alpha = 0.24f),
                                HighDensityCard
                            )
                        )
                    )
                    .border(1.dp, AccentPurple.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .clickable { viewModel.navigateTo(ActiveScreen.REFLEX_TRAINER) }
                    .tvFocusHighlight(shape = RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .testTag("reflex_trainer_banner")
            ) {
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
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(AccentPurple)
                                .border(1.dp, AccentLavender.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.reflex_speed_lab),
                                color = TextPrimary,
                                fontFamily = DisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = stringResource(R.string.reflex_speed_desc),
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AdaptivePositive.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = bestReactionMs?.let { stringResource(R.string.unit_ms_fmt, it.toInt()) }
                                    ?: stringResource(R.string.play_drill),
                                color = AdaptivePositive,
                                fontFamily = TelemetryMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.open_reflex_trainer_cd),
                            tint = AdaptivePositive,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top App Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .alpha(liveDotAlpha)
                                .clip(CircleShape)
                                .background(StatusGreen)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.brand_playvitals),
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp
                        )
                    }
                    Text(
                        text = stringResource(R.string.no_ads_tagline),
                        color = AdaptiveAccent,
                        fontFamily = DisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TopBarIconButton(
                        icon = Icons.Default.Star,
                        contentDescription = stringResource(R.string.rate_share_cd),
                        tint = WarningAmber,
                        bgColor = WarningAmber.copy(alpha = 0.14f),
                        borderColor = WarningAmber.copy(alpha = 0.42f),
                        testTag = "rate_share_button",
                        onClick = { viewModel.openRateShareDialogManually() }
                    )

                    TopBarIconButton(
                        icon = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = stringResource(R.string.onboarding_guide_cd),
                        tint = AdaptiveCyan,
                        bgColor = AdaptiveCyan.copy(alpha = 0.14f),
                        borderColor = AdaptiveCyan.copy(alpha = 0.42f),
                        testTag = "onboarding_help_button",
                        onClick = { viewModel.openOnboarding() }
                    )

                    // Turbo Clean RAM Button with real result & spin animation
                    IconButton(
                        onClick = {
                            if (!isBoosting) {
                                isBoosting = true
                                viewModel.recordBoostAction()
                                coroutineScope.launch {
                                    val optResult = viewModel.cleanBackgroundProcessesAndReturn()
                                    delay(500)
                                    isBoosting = false
                                    boostFeedback = if (optResult.freedMemoryMb > 0) {
                                        context.getString(R.string.memory_optimized_fmt, optResult.freedMemoryMb)
                                    } else {
                                        optResult.message
                                    }
                                    delay(3500)
                                    boostFeedback = null
                                }
                            }
                        },
                        modifier = Modifier
                            .testTag("turbo_boost_button")
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(AccentPurple.copy(alpha = if (isBoosting) 0.9f else 0.25f))
                            .border(1.dp, AccentPurple.copy(alpha = 0.65f), CircleShape)
                            .tvFocusHighlight(shape = CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isBoosting) Icons.Default.Autorenew else Icons.Default.Bolt,
                            contentDescription = stringResource(R.string.turbo_boost_cd),
                            tint = if (isBoosting) Color.White else AdaptiveAccent,
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(if (isBoosting) boostRotation else 0f)
                        )
                    }

                    TopBarIconButton(
                        icon = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.hud_settings_cd),
                        tint = TextPrimary,
                        bgColor = HighDensityCardElevated,
                        borderColor = HighDensityBorder,
                        testTag = "settings_button",
                        onClick = { viewModel.navigateTo(ActiveScreen.HUD_SETTINGS) }
                    )
                }
            }

            // Quick Feedback Toast Banner
            AnimatedVisibility(
                visible = boostFeedback != null,
                enter = fadeIn(tween(220)) + expandVertically(),
                exit = fadeOut(tween(200)) + shrinkVertically()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AdaptivePositive.copy(alpha = 0.14f))
                        .border(1.dp, AdaptivePositive.copy(alpha = 0.48f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = AdaptivePositive,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = boostFeedback ?: "",
                            color = AdaptivePositive,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // In-App Active Session Banner (when fallback session tracker is running)
            AnimatedVisibility(
                visible = isSimulating && selectedGame != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                selectedGame?.let { activeGame ->
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(StatusGreen.copy(alpha = 0.12f))
                                .border(1.5.dp, StatusGreen, RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                ) {
                                    GameIconBadge(
                                        presetIndex = activeGame.iconPresetIndex,
                                        title = activeGame.displayName,
                                        packageName = activeGame.packageName,
                                        size = 38.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = stringResource(R.string.playing_game_fmt, activeGame.displayName),
                                            color = TextPrimary,
                                            fontFamily = DisplayFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(R.string.live_elapsed_fmt, simElapsed / 60, simElapsed % 60),
                                            color = StatusGreen,
                                            fontFamily = TelemetryMonoFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Button(
                                    onClick = { viewModel.finishSimulatedGamingSession() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StatusGreen,
                                        contentColor = Color(0xFF003816)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                                ) {
                                    Text(
                                        text = stringResource(R.string.btn_finish),
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }
            }

            // Adaptive Split Row Layout or Single Column Layout
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1.1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        performanceMetricsCard()
                        actionButtonsGrid()
                    }
                    Column(
                        modifier = Modifier.weight(0.9f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        reflexTrainerBanner()
                        pingWaveform()
                        performanceTrend()
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    performanceMetricsCard()
                    actionButtonsGrid()
                    pingWaveform()
                    performanceTrend()
                    reflexTrainerBanner()
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Game Shelf Header & Manage Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.my_games),
                    color = AdaptiveAccent,
                    fontFamily = DisplayFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Text(
                    text = stringResource(R.string.manage),
                    color = TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(HighDensityCardElevated)
                        .border(1.dp, HighDensityBorder, RoundedCornerShape(8.dp))
                        .clickable { viewModel.navigateTo(ActiveScreen.MANAGE_GAMES) }
                        .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("manage_games_button")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Category & Tag Filter Chips (keyed cleanly so ALL stays highlighted!)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(filterChips, key = { it.key }) { chip ->
                    val isSelected = selectedFilterKey == chip.key
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else HighDensityCard,
                        label = "chip_bg"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else TextSecondary,
                        label = "chip_txt"
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(bgColor)
                            .border(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else HighDensityBorder,
                                RoundedCornerShape(18.dp)
                            )
                            .clickable { selectedFilterKey = chip.key }
                            .tvFocusHighlight(shape = RoundedCornerShape(18.dp))
                            .padding(horizontal = 13.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = chip.label,
                            color = textColor,
                            fontFamily = DisplayFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Games Shelf
            if (displayedGames.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(HighDensityCard)
                        .border(1.dp, HighDensityBorder, RoundedCornerShape(14.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = TextTertiary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = when {
                                launcherGames.isEmpty() -> stringResource(R.string.no_games_shelf)
                                selectedFilterKey == "FAVORITES" -> stringResource(R.string.no_favorites_yet)
                                else -> stringResource(R.string.no_games_tag_fmt, selectedFilterKey)
                            },
                            color = TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { viewModel.navigateTo(ActiveScreen.MANAGE_GAMES) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HighDensityCardElevated,
                                contentColor = AdaptiveAccent
                            ),
                            shape = RoundedCornerShape(10.dp),
                            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                                brush = SolidColor(AdaptiveAccent.copy(alpha = 0.5f))
                            ),
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                        ) {
                            Text(
                                text = stringResource(
                                    if (launcherGames.isEmpty()) R.string.add_installed_apps
                                    else R.string.tap_manage_hint
                                ),
                                fontFamily = DisplayFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(displayedGames, key = { it.packageName }) { game ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .bounceClickScale()
                                .clip(RoundedCornerShape(14.dp))
                                .background(HighDensityCard)
                                .border(1.dp, HighDensityBorder, RoundedCornerShape(14.dp))
                                .clickable { viewModel.openGameDetail(game) }
                                .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 11.dp)
                                .width(98.dp)
                        ) {
                            GameIconBadge(
                                presetIndex = game.iconPresetIndex,
                                title = game.displayName,
                                packageName = game.packageName,
                                size = 54.dp
                            )
                            Spacer(modifier = Modifier.height(7.dp))
                            Text(
                                text = game.displayName,
                                color = TextPrimary,
                                fontFamily = DisplayFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val displayMinutes = (game.totalPlaytimeMillis / 60000L).coerceAtLeast(1L)
                            Text(
                                text = if (game.lastPlayedTimestamp > 0) {
                                    stringResource(R.string.game_played_mins_fmt, displayMinutes.toInt())
                                } else stringResource(R.string.game_ready),
                                color = AdaptivePositive,
                                fontFamily = TelemetryMonoFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium
                            )

                            if (game.tagList.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(5.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(AdaptiveAccent.copy(alpha = 0.14f))
                                        .border(0.8.dp, AdaptiveAccent.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = game.tagList.first(),
                                        color = AdaptiveAccent,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TopBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    bgColor: Color,
    borderColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .testTag(testTag)
            .size(40.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .tvFocusHighlight(shape = CircleShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun MetricBarItem(
    label: String,
    valueText: String,
    fraction: Float,
    barColor: Color
) {
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "metric_bar_$label"
    )
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = valueText,
                color = TextPrimary,
                fontFamily = TelemetryMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(HighDensityCardElevated)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(barColor.copy(alpha = 0.7f), barColor)
                        )
                    )
            )
        }
    }
}

@Composable
private fun DashboardActionCard(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accentColor: Color = TextSecondary,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .bounceClickScale()
            .clip(RoundedCornerShape(14.dp))
            .background(HighDensityCard)
            .border(1.dp, HighDensityBorder, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
            .padding(vertical = 13.dp, horizontal = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    maxLines = 1
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        color = accentColor,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
