package com.example.system

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.CrosshairColorPreset
import com.example.data.model.CrosshairStyle
import com.example.data.model.GameItem
import com.example.data.model.GameProfilePreset
import com.example.data.model.GameSession
import com.example.data.model.HudSettings
import com.example.data.model.HudVisualStyle
import com.example.data.model.ReflexScore
import com.example.data.model.ThemeMode
import com.example.viewmodel.GameModeState
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ParsedBackupBundle(
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val hudSettings: HudSettings?,
    val gameModeClearMemory: Boolean?,
    val gameModeDnd: Boolean?,
    val gameModeKeepAwake: Boolean?,
    val gameModeEnabled: Boolean?,
    val games: List<GameItem>,
    val sessions: List<GameSession>,
    val reflexScores: List<ReflexScore>,
    val favoritePackages: Set<String> = emptySet(),
    val gameCrosshairOverrides: Map<String, GameCrosshairOverride> = emptyMap()
)

object ExportReportHelper {

    const val BACKUP_SCHEMA_VERSION = 4

    fun generateJsonReport(session: GameSession): String {
        val json = JSONObject().apply {
            put("reportId", "PV-${if (session.id != 0L) session.id else session.startTime}")
            put("gameTitle", session.gameTitle)
            put("packageName", session.packageName)
            put("timestampMillis", session.startTime)
            put("durationMillis", session.durationMillis)
            put("durationSeconds", (session.durationMillis / 1000L).coerceAtLeast(1))
            put("overallScore", session.overallScore)

            val scores = JSONObject().apply {
                put("pingScore", session.pingScore)
                put("memoryScore", session.memoryScore)
                put("tempScore", session.tempScore)
            }
            put("scores", scores)

            val metrics = JSONObject().apply {
                put("avgLatencyMs", session.avgLatencyMs)
                put("pingJitterMs", session.pingJitterMs)
                put("minFreeRamPercent", session.minFreeRamPercent)
                put("peakBatteryTempC", session.peakBatteryTempC)
            }
            put("metrics", metrics)

            put("summaryText", session.summaryText)
            if (session.notes.isNotBlank()) put("notes", session.notes)
            if (session.matchTagsCsv.isNotBlank()) put("matchTagsCsv", session.matchTagsCsv)
            put("exportedBy", "PlayVitals Android")
        }
        return json.toString(2)
    }

    fun createJsonReportFile(context: Context, session: GameSession): File? {
        return try {
            val jsonContent = generateJsonReport(session)
            val safeName = session.gameTitle.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "session" }
            val fileName = "playvitals_report_${safeName}_${session.startTime}.json"
            val file = File(context.cacheDir, fileName)
            FileOutputStream(file).use { out ->
                out.write(jsonContent.toByteArray())
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun exportAndShareJson(context: Context, session: GameSession): File? {
        val file = createJsonReportFile(context, session) ?: return null
        shareFile(context, file, "application/json", context.getString(R.string.export_json_title))
        return file
    }

    fun defaultBackupFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "playvitals_backup_$stamp.json"
    }

    fun buildFullBackupJson(
        sessions: List<GameSession>,
        games: List<GameItem>,
        reflexScores: List<ReflexScore>,
        hudSettings: HudSettings,
        gameModeState: GameModeState,
        favoritePackages: Set<String> = emptySet(),
        gameCrosshairOverrides: Map<String, GameCrosshairOverride> = emptyMap()
    ): String {
        val root = JSONObject().apply {
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("exportedBy", "PlayVitals Android")
            put("exportedAtMillis", System.currentTimeMillis())
            put("favoritePackages", JSONArray().apply {
                favoritePackages.sorted().forEach { put(it) }
            })
            put("gameCrosshairOverrides", GameCrosshairOverrides.toJsonObject(gameCrosshairOverrides))
            put("hudSettings", JSONObject().apply {
                put("isHudMasterEnabled", hudSettings.isHudMasterEnabled)
                put("visualStyle", hudSettings.visualStyle.name)
                put("themeMode", hudSettings.themeMode.name)
                put("backgroundOpacity", hudSettings.backgroundOpacity.toDouble())
                put("textSizeScale", hudSettings.textSizeScale.toDouble())
                put("showFreeRam", hudSettings.showFreeRam)
                put("showBatteryTemp", hudSettings.showBatteryTemp)
                put("showBatteryLevel", hudSettings.showBatteryLevel)
                put("showNetworkLatency", hudSettings.showNetworkLatency)
                put("showScreenRefreshRate", hudSettings.showScreenRefreshRate)
                put("showFpsMeter", hudSettings.showFpsMeter)
                put("warnLowRamThreshold", hudSettings.warnLowRamThreshold)
                put("warnHighTempThreshold", hudSettings.warnHighTempThreshold.toDouble())
                put("warnHighPingThreshold", hudSettings.warnHighPingThreshold)
                put("isLiveHudAlertsEnabled", hudSettings.isLiveHudAlertsEnabled)
                put("isAutoRefreshRateLimiterEnabled", hudSettings.isAutoRefreshRateLimiterEnabled)
                put("lowBatteryRefreshRateThreshold", hudSettings.lowBatteryRefreshRateThreshold)
                put("limitedRefreshRateHz", hudSettings.limitedRefreshRateHz)
                put("isCrosshairEnabled", hudSettings.isCrosshairEnabled)
                put("crosshairStyle", hudSettings.crosshairStyle.name)
                put("crosshairColorHex", hudSettings.crosshairColorHex)
                put("crosshairSizeDp", hudSettings.crosshairSizeDp.toDouble())
                put("crosshairOpacity", hudSettings.crosshairOpacity.toDouble())
                put("crosshairThicknessDp", hudSettings.crosshairThicknessDp.toDouble())
                put("breakReminderMinutes", hudSettings.breakReminderMinutes)
            })
            put("gameModeSettings", JSONObject().apply {
                put("isGameModeEnabled", gameModeState.isGameModeEnabled)
                put("clearMemoryEnabled", gameModeState.clearMemoryEnabled)
                put("doNotDisturbEnabled", gameModeState.doNotDisturbEnabled)
                put("keepScreenAwakeEnabled", gameModeState.keepScreenAwakeEnabled)
            })
            put("games", JSONArray().apply {
                games.forEach { g ->
                    put(JSONObject().apply {
                        put("packageName", g.packageName)
                        put("title", g.title)
                        if (g.customName != null) put("customName", g.customName)
                        put("isAutoDetected", g.isAutoDetected)
                        put("isInLauncher", g.isInLauncher)
                        put("iconPresetIndex", g.iconPresetIndex)
                        put("isHudEnabled", g.isHudEnabled)
                        put("tagsCsv", g.tagsCsv)
                        put("profilePreset", g.profilePreset)
                        if (g.customHudStyle != null) put("customHudStyle", g.customHudStyle)
                        put("hudStartMinimized", g.hudStartMinimized)
                        if (g.clearRamOnLaunch != null) put("clearRamOnLaunch", g.clearRamOnLaunch)
                        if (g.dndOnLaunch != null) put("dndOnLaunch", g.dndOnLaunch)
                        if (g.keepScreenAwake != null) put("keepScreenAwake", g.keepScreenAwake)
                        put("totalPlaytimeMillis", g.totalPlaytimeMillis)
                        put("sessionCount", g.sessionCount)
                        put("lastPlayedTimestamp", g.lastPlayedTimestamp)
                        put("minRamRecorded", g.minRamRecorded)
                        put("peakTempRecorded", g.peakTempRecorded.toDouble())
                        put("avgLatencyRecorded", g.avgLatencyRecorded)
                        put("screenRefreshRate", g.screenRefreshRate)
                    })
                }
            })
            put("sessions", JSONArray().apply {
                sessions.forEach { s ->
                    put(JSONObject(generateJsonReport(s)))
                }
            })
            put("reflexScores", JSONArray().apply {
                reflexScores.forEach { r ->
                    put(JSONObject().apply {
                        put("drillType", r.drillType)
                        put("scoreValueMs", r.scoreValueMs)
                        put("accuracyPercent", r.accuracyPercent.toDouble())
                        put("timestamp", r.timestamp)
                        put("rankBadge", r.rankBadge)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun writeBackupJsonToUri(context: Context, uri: Uri, jsonContent: String): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(jsonContent.toByteArray(Charsets.UTF_8))
                out.flush()
                true
            } ?: false
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun readAndParseBackupUri(context: Context, uri: Uri, fallbackHud: HudSettings): ParsedBackupBundle? {
        return try {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: return null
            parseFullBackupJson(raw, fallbackHud)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun parseFullBackupJson(rawJson: String, fallbackHud: HudSettings): ParsedBackupBundle? {
        return try {
            val root = JSONObject(rawJson)
            val hasPlayVitalsMarker = root.has("games") || root.has("sessions") || root.has("hudSettings") || root.has("reflexScores")
            if (!hasPlayVitalsMarker) return null

            val schemaVersion = root.optInt("schemaVersion", 1)
            val exportedAtMillis = root.optLong("exportedAtMillis", 0L)

            val hudObj = root.optJSONObject("hudSettings")
            val parsedHud = hudObj?.let { h ->
                val style = HudVisualStyle.entries.firstOrNull { it.name == h.optString("visualStyle") }
                    ?: fallbackHud.visualStyle
                val theme = ThemeMode.entries.firstOrNull { it.name == h.optString("themeMode") }
                    ?: fallbackHud.themeMode
                val crosshairStyle = CrosshairStyle.entries.firstOrNull { it.name == h.optString("crosshairStyle") }
                    ?: fallbackHud.crosshairStyle
                fallbackHud.copy(
                    isHudMasterEnabled = h.optBoolean("isHudMasterEnabled", fallbackHud.isHudMasterEnabled),
                    visualStyle = style,
                    themeMode = theme,
                    backgroundOpacity = h.optDouble("backgroundOpacity", fallbackHud.backgroundOpacity.toDouble()).toFloat().coerceIn(0.2f, 1.0f),
                    textSizeScale = h.optDouble("textSizeScale", fallbackHud.textSizeScale.toDouble()).toFloat().coerceIn(0.75f, 1.4f),
                    showFreeRam = h.optBoolean("showFreeRam", fallbackHud.showFreeRam),
                    showBatteryTemp = h.optBoolean("showBatteryTemp", fallbackHud.showBatteryTemp),
                    showBatteryLevel = h.optBoolean("showBatteryLevel", fallbackHud.showBatteryLevel),
                    showNetworkLatency = h.optBoolean("showNetworkLatency", fallbackHud.showNetworkLatency),
                    showScreenRefreshRate = h.optBoolean("showScreenRefreshRate", fallbackHud.showScreenRefreshRate),
                    showFpsMeter = h.optBoolean("showFpsMeter", fallbackHud.showFpsMeter),
                    warnLowRamThreshold = h.optInt("warnLowRamThreshold", fallbackHud.warnLowRamThreshold).coerceIn(5, 45),
                    warnHighTempThreshold = h.optDouble("warnHighTempThreshold", fallbackHud.warnHighTempThreshold.toDouble()).toFloat().coerceIn(32f, 50f),
                    warnHighPingThreshold = h.optInt("warnHighPingThreshold", fallbackHud.warnHighPingThreshold).coerceIn(40, 200),
                    isLiveHudAlertsEnabled = h.optBoolean("isLiveHudAlertsEnabled", fallbackHud.isLiveHudAlertsEnabled),
                    isAutoRefreshRateLimiterEnabled = h.optBoolean("isAutoRefreshRateLimiterEnabled", fallbackHud.isAutoRefreshRateLimiterEnabled),
                    lowBatteryRefreshRateThreshold = h.optInt("lowBatteryRefreshRateThreshold", fallbackHud.lowBatteryRefreshRateThreshold).coerceIn(10, 40),
                    limitedRefreshRateHz = h.optInt("limitedRefreshRateHz", fallbackHud.limitedRefreshRateHz).coerceIn(30, 120),
                    isCrosshairEnabled = h.optBoolean("isCrosshairEnabled", fallbackHud.isCrosshairEnabled),
                    crosshairStyle = crosshairStyle,
                    crosshairColorHex = h.optLong("crosshairColorHex", fallbackHud.crosshairColorHex).takeIf { it != 0L } ?: CrosshairColorPreset.NEON_GREEN.colorHex,
                    crosshairSizeDp = h.optDouble("crosshairSizeDp", fallbackHud.crosshairSizeDp.toDouble()).toFloat().coerceIn(16f, 48f),
                    crosshairOpacity = h.optDouble("crosshairOpacity", fallbackHud.crosshairOpacity.toDouble()).toFloat().coerceIn(0.3f, 1.0f),
                    crosshairThicknessDp = h.optDouble("crosshairThicknessDp", fallbackHud.crosshairThicknessDp.toDouble()).toFloat().coerceIn(1.0f, 4.0f),
                    breakReminderMinutes = h.optInt("breakReminderMinutes", fallbackHud.breakReminderMinutes).coerceIn(0, 180)
                )
            }

            val gmObj = root.optJSONObject("gameModeSettings")
            val gmEnabled = gmObj?.takeIf { it.has("isGameModeEnabled") }?.optBoolean("isGameModeEnabled")
            val gmClearRam = gmObj?.takeIf { it.has("clearMemoryEnabled") }?.optBoolean("clearMemoryEnabled")
            val gmDnd = gmObj?.takeIf { it.has("doNotDisturbEnabled") }?.optBoolean("doNotDisturbEnabled")
            val gmKeepAwake = gmObj?.takeIf { it.has("keepScreenAwakeEnabled") }?.optBoolean("keepScreenAwakeEnabled")

            val parsedGames = mutableListOf<GameItem>()
            val gamesArr = root.optJSONArray("games")
            if (gamesArr != null) {
                for (i in 0 until gamesArr.length()) {
                    val g = gamesArr.optJSONObject(i) ?: continue
                    val pkg = g.optString("packageName").trim()
                    if (pkg.isEmpty()) continue
                    val title = g.optString("title").ifBlank { pkg }
                    val preset = GameProfilePreset.fromName(g.optString("profilePreset", GameProfilePreset.GLOBAL_DEFAULT.name))
                    val customStyle = g.optString("customHudStyle", "").takeIf { name ->
                        HudVisualStyle.entries.any { it.name == name }
                    }
                    parsedGames.add(
                        GameItem(
                            packageName = pkg,
                            title = title,
                            customName = g.optString("customName", "").takeIf { it.isNotBlank() },
                            isAutoDetected = g.optBoolean("isAutoDetected", false),
                            isInLauncher = g.optBoolean("isInLauncher", true),
                            iconPresetIndex = g.optInt("iconPresetIndex", 0),
                            totalPlaytimeMillis = g.optLong("totalPlaytimeMillis", 0L).coerceAtLeast(0L),
                            sessionCount = g.optInt("sessionCount", 0).coerceAtLeast(0),
                            lastPlayedTimestamp = g.optLong("lastPlayedTimestamp", 0L).coerceAtLeast(0L),
                            minRamRecorded = g.optInt("minRamRecorded", 0).coerceIn(0, 100),
                            peakTempRecorded = g.optDouble("peakTempRecorded", 0.0).toFloat().coerceAtLeast(0f),
                            avgLatencyRecorded = g.optInt("avgLatencyRecorded", 0).coerceAtLeast(0),
                            screenRefreshRate = g.optInt("screenRefreshRate", 0).coerceAtLeast(0),
                            isHudEnabled = g.optBoolean("isHudEnabled", true),
                            tagsCsv = g.optString("tagsCsv", ""),
                            profilePreset = preset.name,
                            customHudStyle = customStyle,
                            hudStartMinimized = g.optBoolean("hudStartMinimized", false),
                            clearRamOnLaunch = if (g.has("clearRamOnLaunch") && !g.isNull("clearRamOnLaunch")) g.optBoolean("clearRamOnLaunch") else null,
                            dndOnLaunch = if (g.has("dndOnLaunch") && !g.isNull("dndOnLaunch")) g.optBoolean("dndOnLaunch") else null,
                            keepScreenAwake = if (g.has("keepScreenAwake") && !g.isNull("keepScreenAwake")) g.optBoolean("keepScreenAwake") else null
                        )
                    )
                }
            }

            val parsedSessions = mutableListOf<GameSession>()
            val sessionsArr = root.optJSONArray("sessions")
            if (sessionsArr != null) {
                for (i in 0 until sessionsArr.length()) {
                    val s = sessionsArr.optJSONObject(i) ?: continue
                    val pkg = s.optString("packageName").trim()
                    if (pkg.isEmpty()) continue
                    val scores = s.optJSONObject("scores")
                    val metrics = s.optJSONObject("metrics")
                    val durationMillis = when {
                        s.has("durationMillis") -> s.optLong("durationMillis", 1000L)
                        s.has("durationSeconds") -> s.optLong("durationSeconds", 1L) * 1000L
                        else -> 1000L
                    }.coerceAtLeast(1000L)
                    parsedSessions.add(
                        GameSession(
                            id = 0L,
                            packageName = pkg,
                            gameTitle = s.optString("gameTitle").ifBlank { pkg },
                            startTime = s.optLong("timestampMillis", System.currentTimeMillis()),
                            durationMillis = durationMillis,
                            avgLatencyMs = (metrics?.optInt("avgLatencyMs", 0) ?: s.optInt("avgLatencyMs", 0)).coerceAtLeast(0),
                            pingJitterMs = (metrics?.optInt("pingJitterMs", 0) ?: s.optInt("pingJitterMs", 0)).coerceAtLeast(0),
                            minFreeRamPercent = (metrics?.optInt("minFreeRamPercent", 0) ?: s.optInt("minFreeRamPercent", 0)).coerceIn(0, 100),
                            peakBatteryTempC = (metrics?.optDouble("peakBatteryTempC", 0.0) ?: s.optDouble("peakBatteryTempC", 0.0)).toFloat().coerceAtLeast(0f),
                            overallScore = s.optInt("overallScore", 0).coerceIn(0, 100),
                            pingScore = (scores?.optInt("pingScore", 0) ?: s.optInt("pingScore", 0)).coerceIn(0, 100),
                            memoryScore = (scores?.optInt("memoryScore", 0) ?: s.optInt("memoryScore", 0)).coerceIn(0, 100),
                            tempScore = (scores?.optInt("tempScore", 0) ?: s.optInt("tempScore", 0)).coerceIn(0, 100),
                            summaryText = s.optString("summaryText", ""),
                            notes = s.optString("notes", ""),
                            matchTagsCsv = s.optString("matchTagsCsv", "")
                        )
                    )
                }
            }

            val parsedReflex = mutableListOf<ReflexScore>()
            val reflexArr = root.optJSONArray("reflexScores")
            if (reflexArr != null) {
                for (i in 0 until reflexArr.length()) {
                    val r = reflexArr.optJSONObject(i) ?: continue
                    val drill = r.optString("drillType").trim()
                    if (drill != "REACTION_SPEED" && drill != "TARGET_BLITZ" && drill != "GRIDSHOT_PRECISION" && drill != "TARGET_TRACKING") continue
                    val scoreMs = r.optLong("scoreValueMs", 0L)
                    if (scoreMs <= 0L) continue
                    parsedReflex.add(
                        ReflexScore(
                            id = 0L,
                            drillType = drill,
                            scoreValueMs = scoreMs,
                            accuracyPercent = r.optDouble("accuracyPercent", 100.0).toFloat().coerceIn(0f, 100f),
                            timestamp = r.optLong("timestamp", System.currentTimeMillis()),
                            rankBadge = r.optString("rankBadge", "SOLID")
                        )
                    )
                }
            }

            val parsedFavorites = mutableSetOf<String>()
            val favArr = root.optJSONArray("favoritePackages")
            if (favArr != null) {
                for (i in 0 until favArr.length()) {
                    val pkg = favArr.optString(i).trim()
                    if (pkg.isNotEmpty()) parsedFavorites.add(pkg)
                }
            }

            val parsedCrosshairOverrides = GameCrosshairOverrides.fromJsonObject(root.optJSONObject("gameCrosshairOverrides"))

            ParsedBackupBundle(
                schemaVersion = schemaVersion,
                exportedAtMillis = exportedAtMillis,
                hudSettings = parsedHud,
                gameModeClearMemory = gmClearRam,
                gameModeDnd = gmDnd,
                gameModeKeepAwake = gmKeepAwake,
                gameModeEnabled = gmEnabled,
                games = parsedGames,
                sessions = parsedSessions,
                reflexScores = parsedReflex,
                favoritePackages = parsedFavorites,
                gameCrosshairOverrides = parsedCrosshairOverrides
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun createFullBackupJsonFile(
        context: Context,
        sessions: List<GameSession>,
        games: List<GameItem>,
        reflexScores: List<ReflexScore>,
        hudSettings: HudSettings,
        gameModeState: GameModeState,
        favoritePackages: Set<String> = emptySet(),
        gameCrosshairOverrides: Map<String, GameCrosshairOverride> = emptyMap()
    ): File? {
        return try {
            val content = buildFullBackupJson(sessions, games, reflexScores, hudSettings, gameModeState, favoritePackages, gameCrosshairOverrides)
            val file = File(context.cacheDir, defaultBackupFileName())
            FileOutputStream(file).use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun createPdfReportFile(context: Context, session: GameSession): File? {
        val pdfDocument = PdfDocument()
        return try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 20f
                isFakeBoldText = true
            }

            val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 13f
                isFakeBoldText = true
            }

            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 12f
            }

            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#15803D")
                textSize = 15f
                isFakeBoldText = true
            }

            val dividerPaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 1f
            }

            var y = 56f
            canvas.drawText(context.getString(R.string.pdf_report_header), 40f, y, titlePaint)
            y += 26f
            canvas.drawText(context.getString(R.string.pdf_game_fmt, session.gameTitle, session.packageName), 40f, y, subtitlePaint)
            y += 20f

            val mins = (session.durationMillis / 60000L).coerceAtLeast(1)
            val dateText = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(session.startTime))
            canvas.drawText(context.getString(R.string.pdf_date_duration_fmt, dateText, mins), 40f, y, bodyPaint)
            y += 18f
            canvas.drawLine(40f, y, 555f, y, dividerPaint)
            y += 28f

            canvas.drawText(context.getString(R.string.pdf_overall_score_fmt, session.overallScore), 40f, y, accentPaint)
            y += 30f

            canvas.drawText(context.getString(R.string.pdf_perf_breakdown), 40f, y, subtitlePaint)
            y += 22f
            canvas.drawText(context.getString(R.string.pdf_ping_stability_fmt, session.pingScore), 56f, y, bodyPaint)
            y += 18f
            canvas.drawText(context.getString(R.string.pdf_memory_headroom_fmt, session.memoryScore), 56f, y, bodyPaint)
            y += 18f
            canvas.drawText(context.getString(R.string.pdf_thermal_control_fmt, session.tempScore), 56f, y, bodyPaint)
            y += 30f

            canvas.drawText(context.getString(R.string.pdf_telemetry_readings), 40f, y, subtitlePaint)
            y += 22f
            val latencyLine = if (session.avgLatencyMs > 0) {
                context.getString(R.string.pdf_avg_latency_fmt, session.avgLatencyMs, session.pingJitterMs)
            } else {
                context.getString(R.string.pdf_latency_unavailable)
            }
            canvas.drawText(latencyLine, 56f, y, bodyPaint)
            y += 18f
            canvas.drawText(context.getString(R.string.pdf_min_ram_fmt, session.minFreeRamPercent), 56f, y, bodyPaint)
            y += 18f
            val tempLine = if (session.peakBatteryTempC > 0f) {
                context.getString(R.string.pdf_peak_temp_fmt, String.format(Locale.getDefault(), "%.1f", session.peakBatteryTempC))
            } else {
                context.getString(R.string.pdf_peak_temp_unavailable)
            }
            canvas.drawText(tempLine, 56f, y, bodyPaint)
            y += 30f

            canvas.drawText(context.getString(R.string.pdf_session_summary), 40f, y, subtitlePaint)
            y += 20f
            drawWrappedText(canvas, session.summaryText, 56f, y, 495f, 18f, bodyPaint)

            pdfDocument.finishPage(page)

            val safeName = session.gameTitle.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "session" }
            val fileName = "playvitals_report_${safeName}_${session.startTime}.pdf"
            val file = File(context.cacheDir, fileName)
            FileOutputStream(file).use { out ->
                pdfDocument.writeTo(out)
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            pdfDocument.close()
        }
    }

    fun exportAndSharePdf(context: Context, session: GameSession): File? {
        val file = createPdfReportFile(context, session) ?: return null
        shareFile(context, file, "application/pdf", context.getString(R.string.export_pdf_title))
        return file
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        startX: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint
    ) {
        val words = text.split(" ")
        var line = ""
        var y = startY
        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                canvas.drawText(line, startX, y, paint)
                y += lineHeight
                line = word
            } else {
                line = candidate
            }
        }
        if (line.isNotEmpty()) {
            canvas.drawText(line, startX, y, paint)
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
        }
    }
}
