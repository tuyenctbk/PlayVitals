package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.GameItem
import com.example.data.model.GameSession
import com.example.system.ExportReportHelper
import com.example.system.GamingGoalsEvaluator
import com.example.system.InsightsAnalytics
import com.example.system.LiveDeviceStats
import com.example.system.WeeklyRecapImageGenerator
import com.example.ui.components.InsightsAggregateStrip
import com.example.ui.components.InsightsGameFilterBar
import com.example.ui.components.NetworkPingDiagnosticsDialog
import com.example.ui.components.PerGameLeaderboardCard
import com.example.ui.components.SessionHistoryBrowserCard
import com.example.ui.components.SessionPerformanceTrendChart
import com.example.ui.components.ThermalCooldownCard
import com.example.ui.components.WeeklyGoalsBadgesCard
import com.example.ui.theme.*
import com.example.viewmodel.PlayVitalsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun GameInsightsScreen(
    viewModel: PlayVitalsViewModel,
    liveStats: LiveDeviceStats,
    allGames: List<GameItem>,
    allSessions: List<GameSession>,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    var selectedGamePackage by remember { mutableStateOf<String?>(null) }

    val gameRankings = remember(allGames, allSessions) {
        InsightsAnalytics.computeGameRankings(allGames, allSessions)
    }

    LaunchedEffect(gameRankings) {
        if (selectedGamePackage != null && gameRankings.none { it.packageName == selectedGamePackage }) {
            selectedGamePackage = null
        }
    }

    val filteredSessions = remember(allSessions, selectedGamePackage) {
        InsightsAnalytics.filterSessions(allSessions, selectedGamePackage)
    }
    val aggregateSummary = remember(filteredSessions) {
        InsightsAnalytics.computeAggregateSummary(filteredSessions)
    }
    val weeklyGoalMinutes by viewModel.weeklyGoalMinutes.collectAsStateWithLifecycle()
    val dailyWarmupState by viewModel.dailyWarmupState.collectAsStateWithLifecycle()
    val weeklyGoalsSummary = remember(allSessions, weeklyGoalMinutes, dailyWarmupState.bestStreakDays) {
        GamingGoalsEvaluator.evaluate(
            allSessions = allSessions,
            weeklyGoalMinutes = weeklyGoalMinutes,
            bestWarmupStreakDays = dailyWarmupState.bestStreakDays
        )
    }

    val totalPlaytimeMinutes = (allGames.sumOf { it.totalPlaytimeMillis } / 60000L).coerceAtLeast(0)
    val formattedTotalPlaytime = if (totalPlaytimeMinutes >= 60) {
        stringResource(R.string.unit_hours_minutes_fmt, (totalPlaytimeMinutes / 60).toInt(), (totalPlaytimeMinutes % 60).toInt())
    } else {
        stringResource(R.string.unit_minutes_fmt, totalPlaytimeMinutes.toInt())
    }
    val totalSessionsCount = (allGames.sumOf { it.sessionCount }).coerceAtLeast(allSessions.size)
    val mostPlayedGame = remember(allGames) {
        allGames.filter { it.totalPlaytimeMillis > 0 }.maxByOrNull { it.totalPlaytimeMillis }
    }
    val freeStoragePercent = (100 - liveStats.storageUsedPercent).coerceIn(0, 100)

    var isCleaningMemory by remember { mutableStateOf(false) }
    var memoryFeedback by remember { mutableStateOf<String?>(null) }
    var showPingDiagnostics by remember { mutableStateOf(false) }
    var isSharingRecap by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val recapShareTitle = stringResource(R.string.goals_share_recap_title)

    val analyticsAndHistoryColumn: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (gameRankings.isNotEmpty()) {
                InsightsGameFilterBar(
                    rankings = gameRankings,
                    selectedPackage = selectedGamePackage,
                    onSelectPackage = { selectedGamePackage = it }
                )
            }

            InsightsAggregateStrip(summary = aggregateSummary)

            WeeklyGoalsBadgesCard(
                summary = weeklyGoalsSummary,
                onSelectGoalMinutes = { viewModel.updateWeeklyGoalMinutes(it) },
                isSharingRecap = isSharingRecap,
                onShareRecap = {
                    if (!isSharingRecap) {
                        isSharingRecap = true
                        scope.launch {
                            val file = withContext(Dispatchers.IO) {
                                WeeklyRecapImageGenerator.createWeeklyRecapPngFile(context, weeklyGoalsSummary)
                            }
                            isSharingRecap = false
                            if (file != null) {
                                ExportReportHelper.shareFile(context, file, "image/png", recapShareTitle)
                            }
                        }
                    }
                }
            )

            SessionPerformanceTrendChart(sessions = filteredSessions)

            PerGameLeaderboardCard(
                rankings = gameRankings,
                allGames = allGames,
                onOpenGame = { viewModel.openGameDetail(it) }
            )

            SessionHistoryBrowserCard(
                sessions = filteredSessions,
                onOpenSession = { viewModel.openSessionReport(it) },
                onDeleteSession = { viewModel.deleteSession(it) }
            )
        }
    }

    val deviceHealthColumn: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.insights_device_health_title),
                color = TextTertiary,
                fontFamily = DisplayFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            InsightCard(
                icon = Icons.Default.Schedule,
                title = stringResource(R.string.total_tracked_playtime),
                value = formattedTotalPlaytime,
                description = stringResource(R.string.across_sessions_fmt, totalSessionsCount),
                valueColor = AdaptivePositive
            )

            InsightCard(
                icon = Icons.Default.EmojiEvents,
                title = stringResource(R.string.most_played),
                value = if (mostPlayedGame != null) {
                    stringResource(R.string.unit_minutes_fmt, (mostPlayedGame.totalPlaytimeMillis / 60000L).coerceAtLeast(1).toInt())
                } else {
                    stringResource(R.string.unit_minutes_fmt, 0)
                },
                description = if (mostPlayedGame != null) {
                    stringResource(R.string.most_played_desc_fmt, mostPlayedGame.displayName)
                } else {
                    stringResource(R.string.most_played_empty)
                },
                valueColor = AdaptiveAccent,
                onClick = mostPlayedGame?.let { game -> { viewModel.openGameDetail(game) } }
            )

            val isLatencyHigh = liveStats.networkLatencyMs > 100
            InsightCard(
                icon = Icons.Default.NetworkCheck,
                title = stringResource(
                    if (isLatencyHigh) R.string.latency_elevated else R.string.latency_optimal
                ),
                value = if (liveStats.networkLatencyMs > 0) {
                    stringResource(R.string.unit_ms_fmt, liveStats.networkLatencyMs)
                } else {
                    stringResource(R.string.val_unavailable)
                },
                description = stringResource(
                    R.string.latency_desc_fmt,
                    String.format(Locale.getDefault(), "%.0f", liveStats.packetLossPercent)
                ),
                valueColor = if (isLatencyHigh) WarningAmber else AdaptivePositive,
                actionButton = {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { showPingDiagnostics = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdaptiveCyan.copy(alpha = 0.14f),
                            contentColor = AdaptiveCyan
                        ),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AdaptiveCyan.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .bounceClickScale()
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            .testTag("insights_ping_diag_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NetworkCheck,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.insights_ping_diag_cta),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )

            val isRamHealthy = liveStats.freeRamPercent > 25
            InsightCard(
                icon = Icons.Default.Memory,
                title = stringResource(R.string.free_ram_now),
                value = "${liveStats.freeRamPercent}%",
                description = stringResource(
                    if (isRamHealthy) R.string.ram_healthy_desc else R.string.ram_tight_desc
                ),
                valueColor = if (isRamHealthy) AdaptivePositive else WarningAmber,
                actionButton = {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (!isCleaningMemory) {
                                    isCleaningMemory = true
                                    scope.launch {
                                        val result = viewModel.cleanBackgroundProcessesAndReturn()
                                        isCleaningMemory = false
                                        memoryFeedback = result.message
                                        delay(4000)
                                        memoryFeedback = null
                                    }
                                }
                            },
                            enabled = !isCleaningMemory,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DarkSurfaceElevated,
                                contentColor = AdaptivePositive
                            ),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AdaptivePositive.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .bounceClickScale()
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                                .testTag("insights_clear_memory_button")
                        ) {
                            if (isCleaningMemory) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    color = AdaptivePositive,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = stringResource(R.string.optimizing_status), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.clear_memory),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = memoryFeedback != null,
                            enter = expandVertically() + fadeIn(),
                            exit = fadeOut()
                        ) {
                            Text(
                                text = memoryFeedback ?: "",
                                color = AdaptivePositive,
                                fontFamily = TelemetryMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            )

            ThermalCooldownCard(liveStats = liveStats)

            val isStorageLow = freeStoragePercent <= 15
            InsightCard(
                icon = Icons.Default.Storage,
                title = stringResource(R.string.free_storage_title),
                value = "$freeStoragePercent%",
                description = stringResource(
                    if (isStorageLow) R.string.storage_low_desc else R.string.storage_healthy_desc
                ),
                valueColor = if (isStorageLow) WarningAmber else AdaptivePositive
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(DarkCanvas)
    ) {
        val isWide = maxWidth >= 760.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Insights,
                    contentDescription = null,
                    tint = AdaptivePositive,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.game_insights),
                    color = TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.insights_subtitle),
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.weight(1.15f)) { analyticsAndHistoryColumn() }
                    Box(modifier = Modifier.weight(0.85f)) { deviceHealthColumn() }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    analyticsAndHistoryColumn()
                    deviceHealthColumn()
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showPingDiagnostics) {
        NetworkPingDiagnosticsDialog(
            onDismiss = { showPingDiagnostics = false }
        )
    }
}

@Composable
private fun InsightCard(
    icon: ImageVector,
    title: String,
    value: String,
    description: String,
    valueColor: Color,
    onClick: (() -> Unit)? = null,
    actionButton: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = Modifier
            .fillMaxWidth()
            .let { mod ->
                if (onClick != null) {
                    mod
                        .bounceClickScale()
                        .clip(RoundedCornerShape(16.dp))
                        .tvFocusHighlight(shape = RoundedCornerShape(16.dp))
                        .clickable { onClick() }
                } else mod
            }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                            .background(valueColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = valueColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = value,
                        color = valueColor,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (onClick != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.view_details_cd),
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            actionButton?.invoke()
        }
    }
}
