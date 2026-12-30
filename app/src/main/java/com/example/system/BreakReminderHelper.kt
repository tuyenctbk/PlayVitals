package com.example.system

object BreakReminderHelper {

    val PRESET_MINUTES = listOf(0, 30, 45, 60, 90)
    const val DEFAULT_SNOOZE_MINUTES = 10

    fun shouldShowReminder(
        elapsedSeconds: Long,
        intervalMinutes: Int,
        snoozedUntilSeconds: Long
    ): Boolean {
        if (intervalMinutes <= 0) return false
        val thresholdSeconds = intervalMinutes.toLong() * 60L
        return elapsedSeconds >= thresholdSeconds && elapsedSeconds >= snoozedUntilSeconds
    }

    fun nextSnoozeSeconds(
        elapsedSeconds: Long,
        snoozeMinutes: Int = DEFAULT_SNOOZE_MINUTES
    ): Long {
        return elapsedSeconds + snoozeMinutes.toLong() * 60L
    }

    fun nextCycleSeconds(
        elapsedSeconds: Long,
        intervalMinutes: Int
    ): Long {
        if (intervalMinutes <= 0) return Long.MAX_VALUE
        val intervalSec = intervalMinutes.toLong() * 60L
        val completedCycles = (elapsedSeconds / intervalSec) + 1L
        return completedCycles * intervalSec
    }
}
