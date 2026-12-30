package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.example.data.model.GameItem
import com.example.data.model.GameSession
import com.example.system.GamePerformanceRanking
import com.example.system.InsightsAggregateSummary
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InsightsGameFilterBar(
    rankings: List<GamePerformanceRanking>,
    selectedPackage: String?,
    onSelectPackage: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (rankings.isEmpty()) return

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("insights_game_filter_row")
    ) {
        item(key = "filter_all") {
            InsightsFilterChip(
                label = stringResource(R.string.insights_filter_all_games),
                selected = selectedPackage == null,
                onClick = { onSelectPackage(null) },
                testTag = "insights_filter_all"
            )
        }
        items(rankings, key = { it.packageName }) { item ->
            InsightsFilterChip(
                label = item.displayName,
                selected = selectedPackage == item.packageName,
                onClick = { onSelectPackage(item.packageName) },
                testTag = "insights_filter_${item.packageName}"
            )
        }
    }
}

@Composable
private fun InsightsFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) AdaptivePositive.copy(alpha = 0.16f) else DarkSurface,
        border = BorderStroke(1.dp, if (selected) AdaptivePositive else DarkBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .tvFocusHighlight(shape = RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                color = if (selected) AdaptivePositive else TextSecondary,
                fontFamily = DisplayFontFamily,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun InsightsAggregateStrip(
    summary: InsightsAggregateSummary,
    modifier: Modifier = Modifier
) {
    val unavailable = stringResource(R.string.val_unavailable)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("insights_aggregate_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val scoreColor = when {
            summary.sessionCount == 0 -> TextSecondary
            summary.avgOverallScore >= 80 -> AdaptivePositive
            summary.avgOverallScore >= 60 -> WarningAmber
            else -> CriticalRed
        }
        InsightsKpiTile(
            label = stringResource(R.string.insights_avg_score),
            value = if (summary.sessionCount > 0) {
                stringResource(R.string.insights_score_badge_fmt, summary.avgOverallScore)
            } else unavailable,
            valueColor = scoreColor,
            modifier = Modifier.weight(1f)
        )
        InsightsKpiTile(
            label = stringResource(R.string.insights_avg_ping),
            value = if (summary.avgLatencyMs > 0) {
                stringResource(R.string.unit_ms_fmt, summary.avgLatencyMs)
            } else unavailable,
            valueColor = if (summary.avgLatencyMs > 100) WarningAmber else AdaptiveCyan,
            modifier = Modifier.weight(1f)
        )
        InsightsKpiTile(
            label = stringResource(R.string.insights_peak_temp),
            value = if (summary.peakTempC > 0f) {
                String.format(Locale.getDefault(), "%.1f°C", summary.peakTempC)
            } else unavailable,
            valueColor = if (summary.peakTempC > 38f) WarningOrange else AdaptiveAccent,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun InsightsKpiTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp)
        ) {
            Text(
                text = label,
                color = TextTertiary,
                fontFamily = DisplayFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                color = valueColor,
                fontFamily = TelemetryMonoFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PerGameLeaderboardCard(
    rankings: List<GamePerformanceRanking>,
    allGames: List<GameItem>,
    onOpenGame: (GameItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val gamesByPkg = remember(allGames) { allGames.associateBy { it.packageName } }
    val unavailable = stringResource(R.string.val_unavailable)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("insights_per_game_leaderboard")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = WarningOrange,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.insights_game_rankings_title),
                    color = TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (rankings.isEmpty()) {
                Text(
                    text = stringResource(R.string.insights_game_rankings_empty),
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rankings.take(6).forEachIndexed { index, item ->
                        val gameItem = gamesByPkg[item.packageName]
                        val mins = (item.totalPlaytimeMillis / 60000L).coerceAtLeast(1).toInt()
                        val playtimeText = if (mins >= 60) {
                            stringResource(R.string.unit_hours_minutes_fmt, mins / 60, mins % 60)
                        } else {
                            stringResource(R.string.unit_minutes_fmt, mins)
                        }
                        val scoreColor = when {
                            item.avgOverallScore >= 80 -> AdaptivePositive
                            item.avgOverallScore >= 60 -> WarningAmber
                            else -> CriticalRed
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = HighDensityCardElevated,
                            border = BorderStroke(1.dp, DarkBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .let { mod ->
                                    if (gameItem != null) {
                                        mod
                                            .clip(RoundedCornerShape(12.dp))
                                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                                            .clickable { onOpenGame(gameItem) }
                                    } else mod
                                }
                                .testTag("insights_rank_row_${item.packageName}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (index == 0) WarningOrange.copy(alpha = 0.2f)
                                            else scoreColor.copy(alpha = 0.14f)
                                        )
                                ) {
                                    Text(
                                        text = "#${index + 1}",
                                        color = if (index == 0) WarningOrange else scoreColor,
                                        fontFamily = TelemetryMonoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.displayName,
                                        color = TextPrimary,
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(
                                            R.string.insights_ranking_meta_fmt,
                                            item.sessionCount,
                                            playtimeText
                                        ),
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        val pingText = if (item.avgLatencyMs > 0) {
                                            stringResource(R.string.unit_ms_fmt, item.avgLatencyMs)
                                        } else unavailable
                                        val tempText = if (item.peakTempC > 0f) {
                                            String.format(Locale.getDefault(), "%.1f°C", item.peakTempC)
                                        } else unavailable
                                        Text(
                                            text = "${stringResource(R.string.hud_ping_label)} $pingText",
                                            color = TextTertiary,
                                            fontFamily = TelemetryMonoFontFamily,
                                            fontSize = 10.sp
                                        )
                                        Text(
                                            text = tempText,
                                            color = if (item.peakTempC > 38f) WarningOrange else TextTertiary,
                                            fontFamily = TelemetryMonoFontFamily,
                                            fontSize = 10.sp
                                        )
                                        item.scoreDelta?.takeIf { it != 0 }?.let { delta ->
                                            Text(
                                                text = if (delta > 0) {
                                                    stringResource(R.string.insights_delta_up_fmt, delta)
                                                } else {
                                                    stringResource(R.string.insights_delta_down_fmt, delta)
                                                },
                                                color = if (delta > 0) AdaptivePositive else WarningAmber,
                                                fontFamily = TelemetryMonoFontFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Column(horizontalAlignment = Alignment.End) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(scoreColor.copy(alpha = 0.16f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${item.avgOverallScore}",
                                            color = scoreColor,
                                            fontFamily = TelemetryMonoFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }

                                if (gameItem != null) {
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
                    }
                }
            }
        }
    }
}

@Composable
fun SessionHistoryBrowserCard(
    sessions: List<GameSession>,
    onOpenSession: (GameSession) -> Unit,
    onDeleteSession: ((GameSession) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showAll by remember(sessions.size) { mutableStateOf(false) }
    var pendingDeleteSession by remember { mutableStateOf<GameSession?>(null) }
    val displayed = remember(sessions, showAll) {
        if (showAll) sessions else sessions.take(6)
    }
    val dateFormatter = remember {
        SimpleDateFormat("MMM d • h:mm a", Locale.getDefault())
    }
    val unavailable = stringResource(R.string.val_unavailable)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("insights_session_history_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = AdaptiveCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.insights_session_history_title),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                Text(
                    text = stringResource(R.string.insights_session_history_count_fmt, sessions.size),
                    color = TextTertiary,
                    fontFamily = TelemetryMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (sessions.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(HighDensityCardElevated)
                        .padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Insights,
                        contentDescription = null,
                        tint = TextTertiary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.insights_session_history_empty),
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    displayed.forEach { session ->
                        val scoreColor = when {
                            session.overallScore >= 80 -> AdaptivePositive
                            session.overallScore >= 60 -> WarningAmber
                            else -> CriticalRed
                        }
                        val mins = (session.durationMillis / 60000L).coerceAtLeast(1).toInt()
                        val dateLabel = remember(session.startTime) {
                            dateFormatter.format(Date(session.startTime))
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = HighDensityCardElevated,
                            border = BorderStroke(1.dp, DarkBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                                .clickable { onOpenSession(session) }
                                .testTag("insights_session_item_${session.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(scoreColor.copy(alpha = 0.16f))
                                ) {
                                    Text(
                                        text = "${session.overallScore}",
                                        color = scoreColor,
                                        fontFamily = TelemetryMonoFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.gameTitle,
                                        color = TextPrimary,
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$dateLabel • ${stringResource(R.string.unit_minutes_fmt, mins)}",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        val pingText = if (session.avgLatencyMs > 0) {
                                            stringResource(R.string.unit_ms_fmt, session.avgLatencyMs)
                                        } else unavailable
                                        val tempText = if (session.peakBatteryTempC > 0f) {
                                            String.format(Locale.getDefault(), "%.1f°C", session.peakBatteryTempC)
                                        } else unavailable
                                        Text(
                                            text = "${stringResource(R.string.hud_ping_label)} $pingText",
                                            color = AdaptiveCyan,
                                            fontFamily = TelemetryMonoFontFamily,
                                            fontSize = 10.sp
                                        )
                                        Text(
                                            text = "${stringResource(R.string.hud_min_ram)} ${session.minFreeRamPercent}%",
                                            color = AdaptiveAccent,
                                            fontFamily = TelemetryMonoFontFamily,
                                            fontSize = 10.sp
                                        )
                                        Text(
                                            text = tempText,
                                            color = if (session.peakBatteryTempC > 38f) WarningOrange else TextTertiary,
                                            fontFamily = TelemetryMonoFontFamily,
                                            fontSize = 10.sp
                                        )
                                    }
                                }

                                if (onDeleteSession != null) {
                                    IconButton(
                                        onClick = { pendingDeleteSession = session },
                                        modifier = Modifier.testTag("insights_delete_session_${session.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = stringResource(R.string.session_delete_cd),
                                            tint = TextTertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.open_session_report_cd),
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (sessions.size > 6) {
                        TextButton(
                            onClick = { showAll = !showAll },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("insights_toggle_all_sessions")
                        ) {
                            Text(
                                text = if (showAll) {
                                    stringResource(R.string.insights_show_fewer_sessions)
                                } else {
                                    stringResource(R.string.insights_show_all_sessions_fmt, sessions.size)
                                },
                                color = AdaptivePositive,
                                fontFamily = DisplayFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDeleteSession?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSession = null },
            containerColor = HighDensityCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.session_delete_confirm_title),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(stringResource(R.string.session_delete_confirm_body_fmt, target.gameTitle))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSession?.invoke(target)
                        pendingDeleteSession = null
                    },
                    modifier = Modifier.testTag("confirm_delete_session_button")
                ) {
                    Text(
                        text = stringResource(R.string.session_delete_action),
                        color = CriticalRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSession = null }) {
                    Text(stringResource(R.string.btn_cancel), color = TextSecondary)
                }
            }
        )
    }
}
