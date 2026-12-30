package com.example.system

import com.example.data.model.GameSession

data class SessionComparisonDelta(
    val current: GameSession,
    val baseline: GameSession,
    val overallScoreDelta: Int,
    val pingDeltaMs: Int?,
    val jitterDeltaMs: Int?,
    val tempDeltaC: Float?,
    val ramDeltaPercent: Int
)

object SessionComparison {

    fun candidateSessions(
        current: GameSession,
        allSessions: List<GameSession>
    ): List<GameSession> {
        val others = allSessions.filter { candidate ->
            if (current.id != 0L && candidate.id != 0L) {
                candidate.id != current.id
            } else {
                candidate.startTime != current.startTime || candidate.packageName != current.packageName
            }
        }
        val sameGame = others.filter { it.packageName == current.packageName }
            .sortedByDescending { it.startTime }
        val otherGames = others.filter { it.packageName != current.packageName }
            .sortedByDescending { it.startTime }
        return sameGame + otherGames
    }

    fun compare(current: GameSession, baseline: GameSession): SessionComparisonDelta {
        val pingDelta = if (current.avgLatencyMs > 0 && baseline.avgLatencyMs > 0) {
            current.avgLatencyMs - baseline.avgLatencyMs
        } else {
            null
        }
        val jitterDelta = if (current.avgLatencyMs > 0 && baseline.avgLatencyMs > 0) {
            current.pingJitterMs - baseline.pingJitterMs
        } else {
            null
        }
        val tempDelta = if (current.peakBatteryTempC > 0f && baseline.peakBatteryTempC > 0f) {
            current.peakBatteryTempC - baseline.peakBatteryTempC
        } else {
            null
        }
        return SessionComparisonDelta(
            current = current,
            baseline = baseline,
            overallScoreDelta = current.overallScore - baseline.overallScore,
            pingDeltaMs = pingDelta,
            jitterDeltaMs = jitterDelta,
            tempDeltaC = tempDelta,
            ramDeltaPercent = current.minFreeRamPercent - baseline.minFreeRamPercent
        )
    }
}
