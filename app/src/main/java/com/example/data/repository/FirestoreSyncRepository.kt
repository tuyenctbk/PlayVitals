package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.GameItem
import com.example.data.model.GameSession
import com.example.data.model.HudSettings
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class FirestoreSyncRepository(private val context: Context) {

    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    val currentUserId: String?
        get() = auth.currentUser?.uid

    val currentUserEmail: String?
        get() = auth.currentUser?.email

    val isSignedIn: Boolean
        get() = auth.currentUser != null

    suspend fun syncSessionToCloud(session: GameSession): Boolean {
        val uid = currentUserId ?: return false
        return try {
            val sessionData = hashMapOf(
                "sessionId" to session.id,
                "packageName" to session.packageName,
                "gameTitle" to session.gameTitle,
                "startTime" to session.startTime,
                "durationMillis" to session.durationMillis,
                "avgLatencyMs" to session.avgLatencyMs,
                "minFreeRamPercent" to session.minFreeRamPercent,
                "peakBatteryTempC" to session.peakBatteryTempC,
                "overallScore" to session.overallScore,
                "pingScore" to session.pingScore,
                "memoryScore" to session.memoryScore,
                "tempScore" to session.tempScore,
                "summaryText" to session.summaryText,
                "syncedAt" to System.currentTimeMillis()
            )

            val docId = if (session.id != 0L) session.id.toString() else session.startTime.toString()
            firestore.collection("users")
                .document(uid)
                .collection("game_sessions")
                .document(docId)
                .set(sessionData, SetOptions.merge())
                .await()
            true
        } catch (e: Exception) {
            Log.e("FirestoreSync", "Failed to sync session: ${e.message}")
            false
        }
    }

    suspend fun syncSettingsToCloud(settings: HudSettings): Boolean {
        val uid = currentUserId ?: return false
        return try {
            val settingsData = hashMapOf(
                "isHudMasterEnabled" to settings.isHudMasterEnabled,
                "visualStyle" to settings.visualStyle.name,
                "themeMode" to settings.themeMode.name,
                "showFreeRam" to settings.showFreeRam,
                "showBatteryTemp" to settings.showBatteryTemp,
                "showBatteryLevel" to settings.showBatteryLevel,
                "showNetworkLatency" to settings.showNetworkLatency,
                "showScreenRefreshRate" to settings.showScreenRefreshRate,
                "backgroundOpacity" to settings.backgroundOpacity,
                "textSizeScale" to settings.textSizeScale,
                "warnLowRamThreshold" to settings.warnLowRamThreshold,
                "warnHighTempThreshold" to settings.warnHighTempThreshold,
                "isAutoRefreshRateLimiterEnabled" to settings.isAutoRefreshRateLimiterEnabled,
                "lowBatteryRefreshRateThreshold" to settings.lowBatteryRefreshRateThreshold,
                "limitedRefreshRateHz" to settings.limitedRefreshRateHz,
                "hudPositionX" to settings.hudPositionX,
                "hudPositionY" to settings.hudPositionY,
                "syncedAt" to System.currentTimeMillis()
            )

            firestore.collection("users")
                .document(uid)
                .collection("settings")
                .document("hud_preferences")
                .set(settingsData, SetOptions.merge())
                .await()
            true
        } catch (e: Exception) {
            Log.e("FirestoreSync", "Failed to sync settings: ${e.message}")
            false
        }
    }

    suspend fun syncFullBackupToCloud(sessions: List<GameSession>, games: List<GameItem>): Boolean {
        val uid = currentUserId ?: return false
        return try {
            val sessionsList = sessions.map { s ->
                hashMapOf(
                    "id" to s.id,
                    "packageName" to s.packageName,
                    "gameTitle" to s.gameTitle,
                    "startTime" to s.startTime,
                    "durationMillis" to s.durationMillis,
                    "avgLatencyMs" to s.avgLatencyMs,
                    "pingJitterMs" to s.pingJitterMs,
                    "minFreeRamPercent" to s.minFreeRamPercent,
                    "peakBatteryTempC" to s.peakBatteryTempC,
                    "overallScore" to s.overallScore,
                    "pingScore" to s.pingScore,
                    "memoryScore" to s.memoryScore,
                    "tempScore" to s.tempScore,
                    "summaryText" to s.summaryText
                )
            }

            val gameTagsMap = games.associate { game: GameItem -> game.packageName to game.tagsCsv }

            val backupPayload = hashMapOf(
                "backupTimestamp" to System.currentTimeMillis(),
                "sessionCount" to sessions.size,
                "gameTags" to gameTagsMap,
                "sessions" to sessionsList
            )

            firestore.collection("users")
                .document(uid)
                .collection("backups")
                .document("room_database_backup")
                .set(backupPayload)
                .await()
            true
        } catch (e: Exception) {
            Log.e("FirestoreSync", "Failed to perform full cloud backup: ${e.message}")
            false
        }
    }

    suspend fun restoreFullBackupFromCloud(): Pair<List<GameSession>, Map<String, String>>? {
        val uid = currentUserId ?: return null
        return try {
            val doc = firestore.collection("users")
                .document(uid)
                .collection("backups")
                .document("room_database_backup")
                .get()
                .await()

            if (!doc.exists()) return null

            @Suppress("UNCHECKED_CAST")
            val tagsMapRaw = doc.get("gameTags") as? Map<String, String> ?: emptyMap()

            @Suppress("UNCHECKED_CAST")
            val sessionsRaw = doc.get("sessions") as? List<Map<String, Any>> ?: emptyList()

            val restoredSessions = sessionsRaw.mapNotNull { map ->
                val pkg = map["packageName"] as? String ?: return@mapNotNull null
                val title = map["gameTitle"] as? String ?: context.getString(R.string.active_game_default)
                val startTime = (map["startTime"] as? Number)?.toLong() ?: 0L
                val duration = (map["durationMillis"] as? Number)?.toLong() ?: 0L
                val overall = (map["overallScore"] as? Number)?.toInt() ?: 0

                GameSession(
                    id = (map["id"] as? Number)?.toLong() ?: 0L,
                    packageName = pkg,
                    gameTitle = title,
                    startTime = startTime,
                    durationMillis = duration,
                    avgLatencyMs = (map["avgLatencyMs"] as? Number)?.toInt() ?: 0,
                    pingJitterMs = (map["pingJitterMs"] as? Number)?.toInt() ?: 0,
                    minFreeRamPercent = (map["minFreeRamPercent"] as? Number)?.toInt() ?: 0,
                    peakBatteryTempC = (map["peakBatteryTempC"] as? Number)?.toFloat() ?: 0f,
                    overallScore = overall,
                    pingScore = (map["pingScore"] as? Number)?.toInt() ?: 0,
                    memoryScore = (map["memoryScore"] as? Number)?.toInt() ?: 0,
                    tempScore = (map["tempScore"] as? Number)?.toInt() ?: 0,
                    summaryText = map["summaryText"] as? String ?: ""
                )
            }

            Pair(restoredSessions, tagsMapRaw)
        } catch (e: Exception) {
            Log.e("FirestoreSync", "Failed to restore backup from cloud: ${e.message}")
            null
        }
    }

    suspend fun fetchCloudSessions(): List<GameSession> {
        val uid = currentUserId ?: return emptyList()
        return try {
            val snapshot = firestore.collection("users")
                .document(uid)
                .collection("game_sessions")
                .get()
                .await()

            snapshot.documents.mapNotNull { doc ->
                val pkg = doc.getString("packageName") ?: return@mapNotNull null
                val title = doc.getString("gameTitle") ?: context.getString(R.string.active_game_default)
                val startTime = doc.getLong("startTime") ?: 0L
                val duration = doc.getLong("durationMillis") ?: 0L
                val overall = (doc.getLong("overallScore") ?: 0L).toInt()
                val sessionDocId = doc.id.toLongOrNull() ?: 0L

                GameSession(
                    id = sessionDocId,
                    packageName = pkg,
                    gameTitle = title,
                    startTime = startTime,
                    durationMillis = duration,
                    avgLatencyMs = (doc.getLong("avgLatencyMs") ?: 0L).toInt(),
                    pingJitterMs = (doc.getLong("pingJitterMs") ?: 0L).toInt(),
                    minFreeRamPercent = (doc.getLong("minFreeRamPercent") ?: 0L).toInt(),
                    peakBatteryTempC = (doc.getDouble("peakBatteryTempC") ?: 0.0).toFloat(),
                    overallScore = overall,
                    pingScore = (doc.getLong("pingScore") ?: 0L).toInt(),
                    memoryScore = (doc.getLong("memoryScore") ?: 0L).toInt(),
                    tempScore = (doc.getLong("tempScore") ?: 0L).toInt(),
                    summaryText = doc.getString("summaryText") ?: ""
                )
            }
        } catch (e: Exception) {
            Log.e("FirestoreSync", "Failed to fetch sessions: ${e.message}")
            emptyList()
        }
    }
}
