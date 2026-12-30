package com.example.system

import com.example.viewmodel.ReflexDrillType
import java.util.Calendar
import java.util.TimeZone

enum class WarmupGrade {
    S,
    A,
    B,
    C
}

data class DailyWarmupState(
    val dayKey: Long = 0L,
    val reactionDone: Boolean = false,
    val reactionBestTodayMs: Long? = null,
    val blitzDone: Boolean = false,
    val blitzBestTodayMs: Long? = null,
    val gridshotDone: Boolean = false,
    val gridshotBestTodayMs: Long? = null,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val lastCompletedDayKey: Long = 0L,
    val isGuidedModeActive: Boolean = false
) {
    val completedCount: Int
        get() = (if (reactionDone) 1 else 0) +
            (if (blitzDone) 1 else 0) +
            (if (gridshotDone) 1 else 0)

    val isTodayComplete: Boolean
        get() = reactionDone && blitzDone && gridshotDone

    val nextDrill: ReflexDrillType?
        get() = when {
            !reactionDone -> ReflexDrillType.REACTION_SPEED
            !blitzDone -> ReflexDrillType.TARGET_BLITZ
            !gridshotDone -> ReflexDrillType.GRIDSHOT_PRECISION
            else -> null
        }

    val warmupGrade: WarmupGrade?
        get() {
            if (!isTodayComplete) return null
            val rMs = reactionBestTodayMs ?: 350L
            val bMs = blitzBestTodayMs ?: 8000L
            val gMs = gridshotBestTodayMs ?: 900L
            val rPts = when {
                rMs < 205L -> 3
                rMs < 255L -> 2
                rMs < 330L -> 1
                else -> 0
            }
            val bPts = when {
                bMs < 4800L -> 3
                bMs < 7200L -> 2
                bMs < 10000L -> 1
                else -> 0
            }
            val gPts = when {
                gMs <= 500L -> 3
                gMs <= 670L -> 2
                gMs <= 950L -> 1
                else -> 0
            }
            return when (rPts + bPts + gPts) {
                in 8..9 -> WarmupGrade.S
                in 6..7 -> WarmupGrade.A
                in 3..5 -> WarmupGrade.B
                else -> WarmupGrade.C
            }
        }
}

object DailyWarmupEvaluator {

    /**
     * Converts epoch milliseconds into a monotonic local calendar day index
     * compatible with API 24+ without requiring java.time desugaring.
     */
    fun localDayKey(
        timeMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offsetMillis = cal.timeZone.getOffset(cal.timeInMillis)
        return (cal.timeInMillis + offsetMillis) / MILLIS_PER_DAY
    }

    /**
     * Normalizes a persisted warmup state for [todayDayKey]:
     * - Resets today's drill completions when the calendar day rolls over.
     * - Resets [currentStreakDays] to 0 if the user missed yesterday (gap > 1 day).
     */
    fun normalizeForDay(
        stored: DailyWarmupState,
        todayDayKey: Long
    ): DailyWarmupState {
        val effectiveStreak = if (
            stored.lastCompletedDayKey == 0L ||
            todayDayKey - stored.lastCompletedDayKey > 1L
        ) {
            0
        } else {
            stored.currentStreakDays
        }

        return if (stored.dayKey == todayDayKey) {
            stored.copy(
                currentStreakDays = effectiveStreak,
                bestStreakDays = maxOf(stored.bestStreakDays, effectiveStreak)
            )
        } else {
            DailyWarmupState(
                dayKey = todayDayKey,
                currentStreakDays = effectiveStreak,
                bestStreakDays = maxOf(stored.bestStreakDays, effectiveStreak),
                lastCompletedDayKey = stored.lastCompletedDayKey,
                isGuidedModeActive = false
            )
        }
    }

    /**
     * Records completion of [drillType] with [scoreMs] (lower is better for all 3 drills)
     * and increments the consecutive-day streak once all 3 drills are finished on [todayDayKey].
     */
    fun recordDrillCompletion(
        current: DailyWarmupState,
        drillType: ReflexDrillType,
        scoreMs: Long,
        todayDayKey: Long
    ): DailyWarmupState {
        val base = normalizeForDay(current, todayDayKey)
        val safeScore = scoreMs.coerceAtLeast(1L)
        val updated = when (drillType) {
            ReflexDrillType.REACTION_SPEED -> base.copy(
                reactionDone = true,
                reactionBestTodayMs = base.reactionBestTodayMs?.let { minOf(it, safeScore) } ?: safeScore
            )
            ReflexDrillType.TARGET_BLITZ -> base.copy(
                blitzDone = true,
                blitzBestTodayMs = base.blitzBestTodayMs?.let { minOf(it, safeScore) } ?: safeScore
            )
            ReflexDrillType.GRIDSHOT_PRECISION -> base.copy(
                gridshotDone = true,
                gridshotBestTodayMs = base.gridshotBestTodayMs?.let { minOf(it, safeScore) } ?: safeScore
            )
            ReflexDrillType.TARGET_TRACKING -> base
        }

        val justCompletedToday = updated.isTodayComplete && updated.lastCompletedDayKey != todayDayKey
        return if (justCompletedToday) {
            val nextStreak = if (base.lastCompletedDayKey == todayDayKey - 1L) {
                base.currentStreakDays + 1
            } else {
                1
            }
            updated.copy(
                currentStreakDays = nextStreak,
                bestStreakDays = maxOf(base.bestStreakDays, nextStreak),
                lastCompletedDayKey = todayDayKey,
                isGuidedModeActive = false
            )
        } else {
            updated
        }
    }

    private const val MILLIS_PER_DAY = 86_400_000L
}
