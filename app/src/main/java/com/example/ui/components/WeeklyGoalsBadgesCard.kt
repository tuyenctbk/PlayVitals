package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.system.GamingGoalsEvaluator
import com.example.system.MilestoneBadgeId
import com.example.system.MilestoneBadgeState
import com.example.system.WeeklyGoalsSummary
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklyGoalsBadgesCard(
    summary: WeeklyGoalsSummary,
    onSelectGoalMinutes: (Int) -> Unit,
    onShareRecap: (() -> Unit)? = null,
    isSharingRecap: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = if (summary.isGoalMet) AdaptivePositive else AdaptiveAccent
    val progressAnim by animateFloatAsState(
        targetValue = summary.progressFraction,
        label = "weekly_goal_progress"
    )

    val playedText = formatGoalDuration(summary.weeklyPlaytimeMinutes)
    val goalText = formatGoalDuration(summary.weeklyGoalMinutes)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = HighDensityCard,
        border = BorderStroke(1.dp, accent.copy(alpha = if (summary.isGoalMet) 0.55f else 0.30f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_goals_badges_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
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
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = if (summary.isGoalMet) Icons.Default.EmojiEvents else Icons.Default.Flag,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.goals_section_title),
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.goals_progress_fmt, playedText, goalText),
                            color = accent,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (summary.isGoalMet) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AdaptivePositive.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, AdaptivePositive.copy(alpha = 0.45f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = AdaptivePositive,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.goals_goal_met),
                                    color = AdaptivePositive,
                                    fontFamily = DisplayFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    if (onShareRecap != null) {
                        IconButton(
                            onClick = onShareRecap,
                            enabled = !isSharingRecap,
                            modifier = Modifier.testTag("share_weekly_recap_button")
                        ) {
                            if (isSharingRecap) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = AdaptiveCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = stringResource(R.string.goals_share_recap_cd),
                                    tint = AdaptiveCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Progress bar
            LinearProgressIndicator(
                progress = { progressAnim },
                color = accent,
                trackColor = accent.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .testTag("weekly_goal_progress_bar")
            )

            // 7-day recap metrics row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GoalRecapStatPill(
                    label = stringResource(R.string.goals_stat_sessions),
                    value = summary.weeklySessionCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                GoalRecapStatPill(
                    label = stringResource(R.string.goals_stat_avg_score),
                    value = if (summary.weeklySessionCount > 0) summary.weeklyAvgScore.toString() else stringResource(R.string.goals_no_game_yet),
                    modifier = Modifier.weight(1f)
                )
                GoalRecapStatPill(
                    label = stringResource(R.string.goals_stat_best_score),
                    value = if (summary.weeklySessionCount > 0) summary.weeklyBestScore.toString() else stringResource(R.string.goals_no_game_yet),
                    modifier = Modifier.weight(1f)
                )
            }

            summary.topGameTitle?.takeIf { it.isNotBlank() }?.let { topGame ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.goals_stat_top_game),
                        color = TextTertiary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = topGame,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Target preset selector
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.goals_target_label),
                    color = TextTertiary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GamingGoalsEvaluator.GOAL_PRESET_MINUTES.forEach { presetMins ->
                        val isSelected = summary.weeklyGoalMinutes == presetMins
                        val hours = presetMins / 60
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectGoalMinutes(presetMins) },
                            label = {
                                Text(
                                    text = stringResource(R.string.goals_hours_chip_fmt, hours),
                                    fontFamily = TelemetryMonoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("goal_preset_${hours}h")
                        )
                    }
                }
            }

            HorizontalDivider(color = HighDensityBorder)

            // Milestone Badges Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.goals_badges_title),
                    color = TextTertiary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
                Text(
                    text = stringResource(
                        R.string.goals_badges_unlocked_fmt,
                        summary.unlockedBadgeCount,
                        summary.badges.size
                    ),
                    color = if (summary.unlockedBadgeCount > 0) AdaptiveCyan else TextSecondary,
                    fontFamily = TelemetryMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                summary.badges.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { badge ->
                            MilestoneBadgeTile(
                                badge = badge,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun formatGoalDuration(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    return if (safe >= 60) {
        stringResource(R.string.unit_hours_minutes_fmt, safe / 60, safe % 60)
    } else {
        stringResource(R.string.unit_minutes_fmt, safe)
    }
}

@Composable
private fun GoalRecapStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = HighDensityCardElevated,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                color = TextPrimary,
                fontFamily = TelemetryMonoFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = label,
                color = TextTertiary,
                fontFamily = DisplayFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MilestoneBadgeTile(
    badge: MilestoneBadgeState,
    modifier: Modifier = Modifier
) {
    val accent = if (badge.unlocked) AdaptiveCyan else TextTertiary
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (badge.unlocked) AdaptiveCyan.copy(alpha = 0.10f) else HighDensityCardElevated.copy(alpha = 0.7f),
        border = BorderStroke(
            width = 1.dp,
            color = if (badge.unlocked) AdaptiveCyan.copy(alpha = 0.45f) else HighDensityBorder
        ),
        modifier = modifier.testTag("badge_tile_${badge.id.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (badge.unlocked) 0.18f else 0.10f))
            ) {
                Icon(
                    imageVector = if (badge.unlocked) badgeIconFor(badge.id) else Icons.Default.Lock,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(badge.id.titleRes),
                    color = if (badge.unlocked) TextPrimary else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(badge.id.descRes),
                    color = TextTertiary,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun badgeIconFor(id: MilestoneBadgeId): ImageVector = when (id) {
    MilestoneBadgeId.FIRST_DROP -> Icons.Default.RocketLaunch
    MilestoneBadgeId.GRIND_MODE -> Icons.Default.Bolt
    MilestoneBadgeId.VETERAN -> Icons.Default.WorkspacePremium
    MilestoneBadgeId.LOW_PING_SNIPER -> Icons.Default.NetworkCheck
    MilestoneBadgeId.COOL_UNDER_FIRE -> Icons.Default.Thermostat
    MilestoneBadgeId.S_TIER_SCORE -> Icons.Default.Star
    MilestoneBadgeId.WARMUP_STREAK_3 -> Icons.Default.LocalFireDepartment
    MilestoneBadgeId.WEEKLY_GOAL_MET -> Icons.Default.EmojiEvents
}
