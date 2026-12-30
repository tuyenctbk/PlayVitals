package com.example.system

import com.example.data.model.GameItem
import com.example.data.model.GameSession
import kotlin.math.roundToInt

data class GamePerformanceRanking(
    val packageName: String,
    val displayName: String,
    val sessionCount: Int,
    val totalPlaytimeMillis: Long,
    val avgOverallScore: Int,
    val avgLatencyMs: Int,
    val peakTempC: Float,
    val minFreeRamPercent: Int,
    val scoreDelta: Int? = null
)

data class InsightsAggregateSummary(
    val sessionCount: Int,
    val avgOverallScore: Int,
    val avgLatencyMs: Int,
    val peakTempC: Float
)

object InsightsAnalytics {

    fun filterSessions(sessions: List<GameSession>, packageFilter: String?): List<GameSession> {
        if (packageFilter.isNullOrBlank()) return sessions
        return sessions.filter { it.packageName == packageFilter }
    }

    fun computeAggregateSummary(sessions: List<GameSession>): InsightsAggregateSummary {
        if (sessions.isEmpty()) {
            return InsightsAggregateSummary(
                sessionCount = 0,
                avgOverallScore = 0,
                avgLatencyMs = 0,
                peakTempC = 0f
            )
        }
        val avgScore = sessions.map { it.overallScore }.average().roundToInt()
        val validPings = sessions.map { it.avgLatencyMs }.filter { it > 0 }
        val avgPing = if (validPings.isNotEmpty()) validPings.average().roundToInt() else 0
        val peakTemp = sessions.maxOfOrNull { it.peakBatteryTempC } ?: 0f
        return InsightsAggregateSummary(
            sessionCount = sessions.size,
            avgOverallScore = avgScore,
            avgLatencyMs = avgPing,
            peakTempC = peakTemp
        )
    }

    fun computeGameRankings(
        games: List<GameItem>,
        sessions: List<GameSession>
    ): List<GamePerformanceRanking> {
        val gamesByPkg = games.associateBy { it.packageName }
        val sessionsByPkg = sessions.groupBy { it.packageName }

        return sessionsByPkg.map { (pkg, gameSessions) ->
            val sortedNewestFirst = gameSessions.sortedByDescending { it.startTime }
            val gameItem = gamesByPkg[pkg]
            val title = gameItem?.displayName ?: sortedNewestFirst.firstOrNull()?.gameTitle ?: pkg
            val avgScore = sortedNewestFirst.map { it.overallScore }.average().roundToInt()
            val validPings = sortedNewestFirst.map { it.avgLatencyMs }.filter { it > 0 }
            val avgPing = if (validPings.isNotEmpty()) validPings.average().roundToInt() else 0
            val peakTemp = sortedNewestFirst.maxOfOrNull { it.peakBatteryTempC } ?: 0f
            val validRam = sortedNewestFirst.map { it.minFreeRamPercent }.filter { it > 0 }
            val minRam = validRam.minOrNull() ?: 0
            val totalPlaytime = sortedNewestFirst.sumOf { it.durationMillis }
                .coerceAtLeast(gameItem?.totalPlaytimeMillis ?: 0L)

            val delta = if (sortedNewestFirst.size >= 4) {
                val window = minOf(3, sortedNewestFirst.size / 2)
                val recentAvg = sortedNewestFirst.take(window).map { it.overallScore }.average()
                val earlierAvg = sortedNewestFirst.drop(window).map { it.overallScore }.average()
                (recentAvg - earlierAvg).roundToInt()
            } else {
                null
            }

            GamePerformanceRanking(
                packageName = pkg,
                displayName = title,
                sessionCount = sortedNewestFirst.size,
                totalPlaytimeMillis = totalPlaytime,
                avgOverallScore = avgScore,
                avgLatencyMs = avgPing,
                peakTempC = peakTemp,
                minFreeRamPercent = minRam,
                scoreDelta = delta
            )
        }.sortedWith(
            compareByDescending<GamePerformanceRanking> { it.avgOverallScore }
                .thenByDescending { it.sessionCount }
                .thenByDescending { it.totalPlaytimeMillis }
        )
    }
}
