package com.example.data.repository

import com.example.data.db.GameDao
import com.example.data.model.GameItem
import com.example.data.model.GameSession
import com.example.data.model.ReflexScore
import kotlinx.coroutines.flow.Flow

class GameRepository(private val dao: GameDao) {
    val launcherGames: Flow<List<GameItem>> = dao.getLauncherGames()
    val allGames: Flow<List<GameItem>> = dao.getAllInstalledGames()
    val allSessions: Flow<List<GameSession>> = dao.getAllSessions()
    val bestReactionScore: Flow<Long?> = dao.getBestReactionScore()
    val bestBlitzScore: Flow<Long?> = dao.getBestBlitzScore()
    val bestGridshotScore: Flow<Long?> = dao.getBestGridshotScore()

    fun getSessionsForGame(packageName: String): Flow<List<GameSession>> {
        return dao.getSessionsForGame(packageName)
    }

    suspend fun getGame(packageName: String): GameItem? {
        return dao.getGameByPackage(packageName)
    }

    suspend fun getSession(sessionId: Long): GameSession? {
        return dao.getSessionById(sessionId)
    }

    suspend fun insertGames(games: List<GameItem>) {
        dao.insertGames(games)
    }

    suspend fun insertOrUpdateGame(game: GameItem) {
        dao.insertOrUpdateGame(game)
    }

    suspend fun setGameInLauncher(packageName: String, isInLauncher: Boolean) {
        dao.setGameInLauncher(packageName, isInLauncher)
    }

    suspend fun setGameHudEnabled(packageName: String, isHudEnabled: Boolean) {
        dao.setGameHudEnabled(packageName, isHudEnabled)
    }

    suspend fun deleteGame(packageName: String) {
        dao.deleteGame(packageName)
    }

    suspend fun pruneUninstalledUnusedGames(installedPackages: Set<String>) {
        val unused = dao.getUnusedGamePackages()
        val stale = unused.filter { it !in installedPackages }
        if (stale.isNotEmpty()) {
            stale.chunked(500).forEach { chunk ->
                dao.deleteUnusedGames(chunk)
            }
        }
    }

    suspend fun saveSession(session: GameSession): Long {
        val sessionId = dao.insertSession(session)
        // Update game aggregations
        val existingGame = dao.getGameByPackage(session.packageName)
        if (existingGame != null) {
            val updated = existingGame.copy(
                totalPlaytimeMillis = existingGame.totalPlaytimeMillis + session.durationMillis,
                sessionCount = existingGame.sessionCount + 1,
                lastPlayedTimestamp = session.startTime + session.durationMillis,
                minRamRecorded = when {
                    session.minFreeRamPercent <= 0 -> existingGame.minRamRecorded
                    existingGame.minRamRecorded <= 0 -> session.minFreeRamPercent
                    else -> minOf(existingGame.minRamRecorded, session.minFreeRamPercent)
                },
                peakTempRecorded = maxOf(existingGame.peakTempRecorded, session.peakBatteryTempC),
                avgLatencyRecorded = when {
                    session.avgLatencyMs <= 0 -> existingGame.avgLatencyRecorded
                    existingGame.avgLatencyRecorded <= 0 || existingGame.sessionCount <= 0 -> session.avgLatencyMs
                    else -> ((existingGame.avgLatencyRecorded.toLong() * existingGame.sessionCount + session.avgLatencyMs) / (existingGame.sessionCount + 1)).toInt()
                }
            )
            dao.updateGame(updated)
        }
        return sessionId
    }

    suspend fun updateSessionNotes(sessionId: Long, notes: String, matchTagsCsv: String) {
        dao.updateSessionNotes(sessionId, notes, matchTagsCsv)
    }

    suspend fun deleteSession(session: GameSession) {
        dao.deleteSessionById(session.id)
        val existingGame = dao.getGameByPackage(session.packageName) ?: return
        val remaining = dao.getSessionsForGameOnce(session.packageName)
        val validPings = remaining.map { it.avgLatencyMs }.filter { it > 0 }
        val validRams = remaining.map { it.minFreeRamPercent }.filter { it > 0 }
        val updated = existingGame.copy(
            totalPlaytimeMillis = remaining.sumOf { it.durationMillis },
            sessionCount = remaining.size,
            lastPlayedTimestamp = remaining.maxOfOrNull { it.startTime + it.durationMillis } ?: 0L,
            minRamRecorded = validRams.minOrNull() ?: 0,
            peakTempRecorded = remaining.maxOfOrNull { it.peakBatteryTempC } ?: 0f,
            avgLatencyRecorded = if (validPings.isNotEmpty()) validPings.average().toInt() else 0
        )
        dao.updateGame(updated)
    }

    fun getTopScores(drillType: String): Flow<List<ReflexScore>> = dao.getTopScoresForDrill(drillType)

    fun getRecentReflexScores(drillType: String, limit: Int = 30): Flow<List<ReflexScore>> =
        dao.getRecentScoresForDrill(drillType, limit)

    fun getAverageReflexScore(drillType: String): Flow<Double?> =
        dao.getAverageScoreForDrill(drillType)

    fun getReflexAttemptCount(drillType: String): Flow<Int> =
        dao.getAttemptCountForDrill(drillType)

    suspend fun saveReflexScore(score: ReflexScore) {
        dao.insertReflexScore(score)
    }

    suspend fun deleteReflexScore(id: Long) {
        dao.deleteReflexScoreById(id)
    }

    suspend fun clearReflexScores(drillType: String) {
        dao.clearScoresForDrill(drillType)
    }

    val totalReflexScoreCount: Flow<Int> = dao.getTotalReflexScoreCount()

    suspend fun getAllGamesSnapshot(): List<GameItem> = dao.getAllGamesOnce()

    suspend fun getAllSessionsSnapshot(): List<GameSession> = dao.getAllSessionsOnce()

    suspend fun getAllReflexScoresSnapshot(): List<ReflexScore> = dao.getAllReflexScoresOnce()

    suspend fun restoreBackupData(
        games: List<GameItem>,
        sessions: List<GameSession>,
        reflexScores: List<ReflexScore>
    ): Triple<Int, Int, Int> {
        var restoredGames = 0
        for (incoming in games) {
            val existing = dao.getGameByPackage(incoming.packageName)
            if (existing != null) {
                val merged = existing.copy(
                    customName = incoming.customName ?: existing.customName,
                    isInLauncher = incoming.isInLauncher,
                    isHudEnabled = incoming.isHudEnabled,
                    tagsCsv = incoming.tagsCsv.ifBlank { existing.tagsCsv },
                    profilePreset = incoming.profilePreset,
                    customHudStyle = incoming.customHudStyle,
                    hudStartMinimized = incoming.hudStartMinimized,
                    clearRamOnLaunch = incoming.clearRamOnLaunch,
                    dndOnLaunch = incoming.dndOnLaunch,
                    keepScreenAwake = incoming.keepScreenAwake,
                    totalPlaytimeMillis = maxOf(existing.totalPlaytimeMillis, incoming.totalPlaytimeMillis),
                    sessionCount = maxOf(existing.sessionCount, incoming.sessionCount),
                    lastPlayedTimestamp = maxOf(existing.lastPlayedTimestamp, incoming.lastPlayedTimestamp),
                    minRamRecorded = when {
                        incoming.minRamRecorded <= 0 -> existing.minRamRecorded
                        existing.minRamRecorded <= 0 -> incoming.minRamRecorded
                        else -> minOf(existing.minRamRecorded, incoming.minRamRecorded)
                    },
                    peakTempRecorded = maxOf(existing.peakTempRecorded, incoming.peakTempRecorded),
                    avgLatencyRecorded = if (incoming.avgLatencyRecorded > 0) incoming.avgLatencyRecorded else existing.avgLatencyRecorded
                )
                dao.updateGame(merged)
            } else {
                dao.insertOrUpdateGame(incoming)
            }
            restoredGames++
        }

        val existingSessions = dao.getAllSessionsOnce()
            .map { "${it.packageName}_${it.startTime}_${it.durationMillis}" }
            .toHashSet()
        val newSessions = sessions.filter { s ->
            val key = "${s.packageName}_${s.startTime}_${s.durationMillis}"
            existingSessions.add(key)
        }.map { it.copy(id = 0L) }
        if (newSessions.isNotEmpty()) {
            dao.insertSessions(newSessions)
        }

        val existingReflex = dao.getAllReflexScoresOnce()
            .map { "${it.drillType}_${it.timestamp}_${it.scoreValueMs}" }
            .toHashSet()
        val newReflex = reflexScores.filter { r ->
            val key = "${r.drillType}_${r.timestamp}_${r.scoreValueMs}"
            existingReflex.add(key)
        }.map { it.copy(id = 0L) }
        if (newReflex.isNotEmpty()) {
            dao.insertReflexScores(newReflex)
        }

        return Triple(restoredGames, newSessions.size, newReflex.size)
    }
}
