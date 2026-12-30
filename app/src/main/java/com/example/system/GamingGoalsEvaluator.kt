package com.example.system

import androidx.annotation.StringRes
import com.example.R
import com.example.data.model.GameSession

enum class MilestoneBadgeId(
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int
) {
    FIRST_DROP(R.string.badge_first_drop_title, R.string.badge_first_drop_desc),
    GRIND_MODE(R.string.badge_grind_mode_title, R.string.badge_grind_mode_desc),
    VETERAN(R.string.badge_veteran_title, R.string.badge_veteran_desc),
    LOW_PING_SNIPER(R.string.badge_low_ping_title, R.string.badge_low_ping_desc),
    COOL_UNDER_FIRE(R.string.badge_cool_title, R.string.badge_cool_desc),
    S_TIER_SCORE(R.string.badge_s_tier_title, R.string.badge_s_tier_desc),
    WARMUP_STREAK_3(R.string.badge_streak_title, R.string.badge_streak_desc),
    WEEKLY_GOAL_MET(R.string.badge_weekly_goal_title, R.string.badge_weekly_goal_desc)
}

data class MilestoneBadgeState(
    val id: MilestoneBadgeId,
    val unlocked: Boolean
)

data class WeeklyGoalsSummary(
    val weeklyGoalMinutes: Int,
    val weeklyPlaytimeMinutes: Int,
    val weeklySessionCount: Int,
    val weeklyAvgScore: Int,
    val weeklyBestScore: Int,
    val topGameTitle: String?,
    val progressFraction: Float,
    val isGoalMet: Boolean,
    val badges: List<MilestoneBadgeState>
) {
    val unlockedBadgeCount: Int get() = badges.count { it.unlocked }
}

object GamingGoalsEvaluator {

    const val DEFAULT_WEEKLY_GOAL_MINUTES = 300 // 5 hours
    val GOAL_PRESET_MINUTES = listOf(120, 300, 480, 720, 1200)
    private const val SEVEN_DAYS_MILLIS = 7L * 24L * 60L * 60L * 1000L

    fun evaluate(
        allSessions: List<GameSession>,
        weeklyGoalMinutes: Int,
        bestWarmupStreakDays: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): WeeklyGoalsSummary {
        val safeGoal = weeklyGoalMinutes.coerceAtLeast(60)
        val cutoff = nowMillis - SEVEN_DAYS_MILLIS
        val weekSessions = allSessions.filter { it.startTime in cutoff..nowMillis }

        val weekPlaytimeMs = weekSessions.sumOf { it.durationMillis }
        val weekMinutes = (weekPlaytimeMs / 60_000L).toInt()
        val progress = (weekMinutes.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
        val goalMet = weekMinutes >= safeGoal

        val avgScore = if (weekSessions.isNotEmpty()) {
            weekSessions.map { it.overallScore }.average().toInt()
        } else {
            0
        }
        val bestScore = weekSessions.maxOfOrNull { it.overallScore } ?: 0
        val topGameTitle = weekSessions
            .groupBy { it.gameTitle }
            .maxByOrNull { (_, list) -> list.sumOf { it.durationMillis } }
            ?.key

        val hasLowPing = allSessions.any { it.avgLatencyMs in 1..35 }
        val hasCoolSession = allSessions.any { it.durationMillis >= 600_000L && it.peakBatteryTempC in 1f..36f }
        val hasSTier = allSessions.any { it.overallScore >= 90 }

        val badges = listOf(
            MilestoneBadgeState(MilestoneBadgeId.FIRST_DROP, allSessions.isNotEmpty()),
            MilestoneBadgeState(MilestoneBadgeId.GRIND_MODE, allSessions.size >= 10),
            MilestoneBadgeState(MilestoneBadgeId.VETERAN, allSessions.size >= 25),
            MilestoneBadgeState(MilestoneBadgeId.LOW_PING_SNIPER, hasLowPing),
            MilestoneBadgeState(MilestoneBadgeId.COOL_UNDER_FIRE, hasCoolSession),
            MilestoneBadgeState(MilestoneBadgeId.S_TIER_SCORE, hasSTier),
            MilestoneBadgeState(MilestoneBadgeId.WARMUP_STREAK_3, bestWarmupStreakDays >= 3),
            MilestoneBadgeState(MilestoneBadgeId.WEEKLY_GOAL_MET, goalMet)
        )

        return WeeklyGoalsSummary(
            weeklyGoalMinutes = safeGoal,
            weeklyPlaytimeMinutes = weekMinutes,
            weeklySessionCount = weekSessions.size,
            weeklyAvgScore = avgScore,
            weeklyBestScore = bestScore,
            topGameTitle = topGameTitle,
            progressFraction = progress,
            isGoalMet = goalMet,
            badges = badges
        )
    }
}
