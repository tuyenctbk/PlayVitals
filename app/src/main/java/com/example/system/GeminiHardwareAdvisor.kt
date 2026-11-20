package com.example.system

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import com.example.BuildConfig
import com.example.R
import com.example.data.model.GameItem
import com.example.data.model.GameSession
import com.example.data.model.ReflexScore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class AiEngineMode(
    @param:StringRes val displayNameRes: Int,
    @param:StringRes val badgeLabelRes: Int,
    @param:StringRes val descriptionRes: Int
) {
    LOCAL_SMART(
        displayNameRes = R.string.ai_mode_local_name,
        badgeLabelRes = R.string.ai_mode_local_badge,
        descriptionRes = R.string.ai_mode_local_desc
    ),
    BYOK_GEMINI(
        displayNameRes = R.string.ai_mode_byok_name,
        badgeLabelRes = R.string.ai_mode_byok_badge,
        descriptionRes = R.string.ai_mode_byok_desc
    )
}

enum class ByokModelTier(
    val modelId: String,
    @param:StringRes val displayNameRes: Int,
    @param:StringRes val shortNameRes: Int,
    @param:StringRes val quotaNoteRes: Int
) {
    FLASH_LITE(
        modelId = "gemini-2.5-flash-lite",
        displayNameRes = R.string.byok_tier_flash_lite_name,
        shortNameRes = R.string.byok_tier_flash_lite_short,
        quotaNoteRes = R.string.byok_tier_flash_lite_quota
    ),
    FLASH(
        modelId = "gemini-2.5-flash",
        displayNameRes = R.string.byok_tier_flash_name,
        shortNameRes = R.string.byok_tier_flash_short,
        quotaNoteRes = R.string.byok_tier_flash_quota
    )
}

data class AiEngineConfig(
    val mode: AiEngineMode = AiEngineMode.LOCAL_SMART,
    val byokApiKey: String = "",
    val modelTier: ByokModelTier = ByokModelTier.FLASH_LITE
) {
    val hasUsableKey: Boolean
        get() = effectiveApiKey.isNotBlank()

    val effectiveApiKey: String
        get() {
            val userKey = byokApiKey.trim()
            if (userKey.isNotEmpty()) return userKey
            val buildKey = BuildConfig.GEMINI_API_KEY.trim()
            return if (buildKey.isNotEmpty() && buildKey != "MY_GEMINI_API_KEY") buildKey else ""
        }

    val isUsingUserKey: Boolean
        get() = byokApiKey.trim().isNotEmpty()
}

data class AiAdviceResult(
    val text: String,
    val sourceLabel: String,
    val isFromCloud: Boolean,
    val isFallback: Boolean = false,
    val fallbackReason: String? = null
)

data class ByokKeyTestResult(
    val isValid: Boolean,
    val message: String
)

private data class CachedAiEntry(
    val text: String,
    val timestampMs: Long
)

class GeminiHardwareAdvisor(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    // In-memory 5-minute TTL cache so repeated taps avoid wasting the user's BYOK quota
    private val responseCache = ConcurrentHashMap<String, CachedAiEntry>()
    private val cacheTtlMs = 5 * 60 * 1000L

    fun clearCache() {
        responseCache.clear()
    }

    suspend fun getHardwareOptimizationTips(
        stats: LiveDeviceStats,
        targetGame: GameItem? = null,
        sessions: List<GameSession> = emptyList(),
        config: AiEngineConfig = AiEngineConfig()
    ): AiAdviceResult = withContext(Dispatchers.IO) {
        val localBadge = context.getString(AiEngineMode.LOCAL_SMART.badgeLabelRes)
        val localResult = buildLocalHardwareAdvice(stats, targetGame, sessions)
        if (config.mode == AiEngineMode.LOCAL_SMART) {
            return@withContext AiAdviceResult(
                text = localResult,
                sourceLabel = localBadge,
                isFromCloud = false
            )
        }

        val apiKey = config.effectiveApiKey
        if (apiKey.isBlank()) {
            return@withContext AiAdviceResult(
                text = localResult,
                sourceLabel = localBadge,
                isFromCloud = false,
                isFallback = true,
                fallbackReason = context.getString(R.string.ai_fallback_no_key)
            )
        }

        val ramGb = String.format(Locale.US, "%.1f", stats.totalRamBytes / (1024.0 * 1024.0 * 1024.0))
        val gameContext = if (targetGame != null) {
            val tags = targetGame.tagList.joinToString(", ").ifBlank { "General" }
            val avgPing = if (targetGame.avgLatencyRecorded > 0) "${targetGame.avgLatencyRecorded}ms" else "no history"
            val minRam = if (targetGame.minRamRecorded > 0) "${targetGame.minRamRecorded}%" else "no history"
            val peakTemp = if (targetGame.peakTempRecorded > 0f) String.format(Locale.US, "%.1f°C", targetGame.peakTempRecorded) else "no history"
            "Target Game: ${targetGame.displayName} (Tags: $tags | Sessions: ${targetGame.sessionCount} | Avg Ping: $avgPing | Min Free RAM: $minRam | Peak Temp: $peakTemp)"
        } else {
            val recentAvgScore = sessions.take(5).takeIf { it.isNotEmpty() }?.map { it.overallScore }?.average()?.roundToInt()
            "Scope: System-wide gaming profile (Recent Avg Session Score: ${recentAvgScore ?: "N/A"})"
        }

        val refreshStr = if (stats.screenRefreshRateHz > 0) "${stats.screenRefreshRateHz} Hz" else "N/A"
        val resStr = stats.screenResolution.ifBlank { "N/A" }
        val responseLang = Locale.getDefault().displayLanguage
        val prompt = """
            You are an Android Mobile Gaming Performance Engineer.
            Analyze these real device vitals and history:
            - Hardware/GPU: ${stats.gpuRenderer}
            - CPU Cores: ${stats.cpuCores} | Display: $resStr @ $refreshStr
            - RAM: $ramGb GB total (${stats.freeRamPercent}% currently free)
            - Battery: ${stats.batteryLevel}% (Temp: ${if (stats.batteryTempC > 0f) String.format(Locale.US, "%.1f°C", stats.batteryTempC) else "sensor N/A"}, charging=${stats.isCharging})
            - Network: ${if (stats.networkLatencyMs > 0) "${stats.networkLatencyMs}ms RTT" else "offline/idle"}, loss ${String.format(Locale.US, "%.0f%%", stats.packetLossPercent)}
            - $gameContext

            Respond in $responseLang in 4 concise, plain-text bullet points starting with '• ' (no markdown **bold** or # headers):
            • Graphics & Render Scale
            • Frame Rate Cap & Thermal Plan
            • Memory & Background Pipeline
            • Session / Network Tip
        """.trimIndent()

        val cacheKey = "hw:${Locale.getDefault().language}:${targetGame?.packageName ?: "all"}:${config.modelTier.modelId}:${stats.freeRamPercent / 10}:${stats.batteryTempC.roundToInt() / 2}"
        callGeminiOrFallback(
            cacheKey = cacheKey,
            prompt = prompt,
            config = config,
            localFallbackText = localResult
        )
    }

    suspend fun analyzeSessionReport(
        session: GameSession,
        stats: LiveDeviceStats,
        gameHistory: List<GameSession>,
        config: AiEngineConfig = AiEngineConfig()
    ): AiAdviceResult = withContext(Dispatchers.IO) {
        val localBadge = context.getString(AiEngineMode.LOCAL_SMART.badgeLabelRes)
        val localBrief = buildLocalSessionBrief(session, gameHistory)
        if (config.mode == AiEngineMode.LOCAL_SMART) {
            return@withContext AiAdviceResult(
                text = localBrief,
                sourceLabel = localBadge,
                isFromCloud = false
            )
        }

        val apiKey = config.effectiveApiKey
        if (apiKey.isBlank()) {
            return@withContext AiAdviceResult(
                text = localBrief,
                sourceLabel = localBadge,
                isFromCloud = false,
                isFallback = true,
                fallbackReason = context.getString(R.string.ai_fallback_no_key_session)
            )
        }

        val mins = (session.durationMillis / 60000L).coerceAtLeast(1)
        val refreshStr = if (stats.screenRefreshRateHz > 0) "${stats.screenRefreshRateHz} Hz" else "N/A"
        val peakTempStr = if (session.peakBatteryTempC > 0f) String.format(Locale.US, "%.1f°C", session.peakBatteryTempC) else "sensor N/A"
        val pingStr = if (session.avgLatencyMs > 0) "Avg ${session.avgLatencyMs}ms, Jitter ${session.pingJitterMs}ms" else "offline/idle"
        val responseLang = Locale.getDefault().displayLanguage
        val prompt = """
            You are an Android Gaming Telemetry Coach reviewing a finished match.
            Game: ${session.gameTitle} (${mins}m duration)
            Hardware: ${stats.gpuRenderer}, ${stats.cpuCores} cores, $refreshStr
            Session Metrics:
            - Overall Score: ${session.overallScore}/100
            - Ping Score: ${session.pingScore}/100 ($pingStr)
            - Memory Score: ${session.memoryScore}/100 (Lowest Free RAM: ${session.minFreeRamPercent}%)
            - Thermal Score: ${session.tempScore}/100 (Peak Temp: $peakTempStr)
            Prior sessions for this game: ${gameHistory.size}

            Respond in $responseLang. Give a crisp 3-bullet plain-text post-match debrief starting with '• ' (no markdown symbols):
            • Primary Bottleneck
            • What Stayed Strong
            • 2-Step Fix Before Next Match
        """.trimIndent()

        val cacheKey = "session:${Locale.getDefault().language}:${session.id}:${session.overallScore}:${config.modelTier.modelId}"
        callGeminiOrFallback(
            cacheKey = cacheKey,
            prompt = prompt,
            config = config,
            localFallbackText = localBrief
        )
    }

    suspend fun askPerformanceQuestion(
        question: String,
        stats: LiveDeviceStats,
        targetGame: GameItem? = null,
        sessions: List<GameSession> = emptyList(),
        config: AiEngineConfig = AiEngineConfig()
    ): AiAdviceResult = withContext(Dispatchers.IO) {
        val localBadge = context.getString(AiEngineMode.LOCAL_SMART.badgeLabelRes)
        val cleanQuestion = question.trim()
        val localAnswer = buildLocalQuestionAnswer(cleanQuestion, stats, targetGame, sessions)

        if (config.mode == AiEngineMode.LOCAL_SMART) {
            return@withContext AiAdviceResult(
                text = localAnswer,
                sourceLabel = localBadge,
                isFromCloud = false
            )
        }

        if (config.effectiveApiKey.isBlank()) {
            return@withContext AiAdviceResult(
                text = localAnswer,
                sourceLabel = localBadge,
                isFromCloud = false,
                isFallback = true,
                fallbackReason = context.getString(R.string.ai_fallback_no_key_qa)
            )
        }

        val ramGb = String.format(Locale.US, "%.1f", stats.totalRamBytes / (1024.0 * 1024.0 * 1024.0))
        val refreshStr = if (stats.screenRefreshRateHz > 0) "${stats.screenRefreshRateHz} Hz" else "N/A"
        val tempStr = if (stats.batteryTempC > 0f) String.format(Locale.US, "%.1f°C", stats.batteryTempC) else "sensor N/A"
        val pingStr = if (stats.networkLatencyMs > 0) "${stats.networkLatencyMs}ms" else "offline"
        val responseLang = Locale.getDefault().displayLanguage
        val prompt = """
            You are PlayVitals AI Coach on Android.
            Device: ${stats.gpuRenderer}, $ramGb GB RAM (${stats.freeRamPercent}% free), ${stats.cpuCores} cores, $refreshStr, temp=$tempStr, ping=$pingStr.
            ${targetGame?.let { "Selected game: ${it.displayName} (tags=${it.tagsCsv})" } ?: ""}
            User Question: "$cleanQuestion"
            Respond in $responseLang. Answer directly in 3 short plain-text sentences or '• ' bullets grounded in the user's real device numbers. No markdown stars or headers.
        """.trimIndent()

        val cacheKey = "qa:${Locale.getDefault().language}:${cleanQuestion.lowercase(Locale.US)}:${targetGame?.packageName ?: "none"}:${config.modelTier.modelId}"
        callGeminiOrFallback(
            cacheKey = cacheKey,
            prompt = prompt,
            config = config,
            localFallbackText = localAnswer
        )
    }

    suspend fun testByokApiKey(
        apiKey: String,
        modelTier: ByokModelTier
    ): ByokKeyTestResult = withContext(Dispatchers.IO) {
        val trimmed = apiKey.trim()
        if (trimmed.length < 20) {
            return@withContext ByokKeyTestResult(
                isValid = false,
                message = context.getString(R.string.byok_test_too_short)
            )
        }

        try {
            val payload = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", "Reply with OK.")
                            })
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("maxOutputTokens", 8)
                })
            }

            val url = "https://generativelanguage.googleapis.com/v1beta/models/${modelTier.modelId}:generateContent"
            val request = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", trimmed)
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val tierName = context.getString(modelTier.displayNameRes)
            client.newCall(request).execute().use { response ->
                when {
                    response.isSuccessful -> ByokKeyTestResult(
                        isValid = true,
                        message = context.getString(R.string.byok_test_success_fmt, tierName)
                    )
                    response.code == 400 || response.code == 401 || response.code == 403 -> ByokKeyTestResult(
                        isValid = false,
                        message = context.getString(R.string.byok_test_rejected_fmt, response.code)
                    )
                    response.code == 429 -> ByokKeyTestResult(
                        isValid = true,
                        message = context.getString(R.string.byok_test_rate_limited)
                    )
                    else -> ByokKeyTestResult(
                        isValid = false,
                        message = context.getString(R.string.byok_test_unexpected_fmt, response.code)
                    )
                }
            }
        } catch (e: Exception) {
            ByokKeyTestResult(
                isValid = false,
                message = context.getString(
                    R.string.byok_test_network_error_fmt,
                    e.localizedMessage ?: context.getString(R.string.ai_offline_status)
                )
            )
        }
    }

    private fun callGeminiOrFallback(
        cacheKey: String,
        prompt: String,
        config: AiEngineConfig,
        localFallbackText: String
    ): AiAdviceResult {
        val tierName = context.getString(config.modelTier.displayNameRes)
        val localBadge = context.getString(AiEngineMode.LOCAL_SMART.badgeLabelRes)
        val now = System.currentTimeMillis()
        responseCache[cacheKey]?.let { cached ->
            if (now - cached.timestampMs < cacheTtlMs) {
                return AiAdviceResult(
                    text = cached.text,
                    sourceLabel = context.getString(R.string.ai_source_cached_fmt, tierName),
                    isFromCloud = true
                )
            }
        }

        val apiKey = config.effectiveApiKey
        return try {
            val jsonPayload = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", prompt)
                            })
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.45)
                    put("maxOutputTokens", 420)
                })
            }

            val url = "https://generativelanguage.googleapis.com/v1beta/models/${config.modelTier.modelId}:generateContent"
            val httpRequest = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", apiKey)
                .post(jsonPayload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(httpRequest).execute().use { response ->
                val responseBody = response.body?.string()
                if (response.isSuccessful && !responseBody.isNullOrBlank()) {
                    val responseJson = JSONObject(responseBody)
                    val candidates = responseJson.optJSONArray("candidates")
                    val text = candidates
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        ?.trim()
                    if (!text.isNullOrBlank()) {
                        val cleaned = sanitizeGeminiMarkdown(text)
                        responseCache[cacheKey] = CachedAiEntry(cleaned, now)
                        if (responseCache.size > 20) {
                            responseCache.clear()
                            responseCache[cacheKey] = CachedAiEntry(cleaned, now)
                        }
                        return AiAdviceResult(
                            text = cleaned,
                            sourceLabel = context.getString(R.string.ai_source_byok_fmt, tierName),
                            isFromCloud = true
                        )
                    }
                }

                val reason = when (response.code) {
                    400, 401, 403 -> context.getString(R.string.ai_fallback_rejected_fmt, response.code)
                    429 -> context.getString(R.string.ai_fallback_rate_limit)
                    in 500..599 -> context.getString(R.string.ai_fallback_busy_fmt, response.code)
                    else -> context.getString(R.string.ai_fallback_failed_fmt, response.code)
                }
                Log.w("GeminiAdvisor", reason)
                AiAdviceResult(
                    text = localFallbackText,
                    sourceLabel = localBadge,
                    isFromCloud = false,
                    isFallback = true,
                    fallbackReason = reason
                )
            }
        } catch (e: Exception) {
            Log.e("GeminiAdvisor", "Gemini API request failed", e)
            AiAdviceResult(
                text = localFallbackText,
                sourceLabel = localBadge,
                isFromCloud = false,
                isFallback = true,
                fallbackReason = context.getString(R.string.ai_fallback_offline)
            )
        }
    }

    private fun sanitizeGeminiMarkdown(raw: String): String {
        return raw
            .replace("**", "")
            .replace("### ", "")
            .replace("## ", "")
            .lines()
            .joinToString("\n") { line ->
                val trimmed = line.trim()
                when {
                    trimmed.startsWith("* ") -> "• " + trimmed.removePrefix("* ").trim()
                    trimmed.startsWith("- ") -> "• " + trimmed.removePrefix("- ").trim()
                    else -> line
                }
            }
            .trim()
    }

    private fun buildLocalHardwareAdvice(
        stats: LiveDeviceStats,
        targetGame: GameItem?,
        sessions: List<GameSession>
    ): String {
        val locale = Locale.getDefault()
        val ramGbNum = stats.totalRamBytes / (1024.0 * 1024.0 * 1024.0)
        val ramGb = String.format(locale, "%.1f", ramGbNum)
        val na = context.getString(R.string.val_unavailable)
        val resText = stats.screenResolution.ifBlank { na }
        val localCompTag = context.getString(R.string.tag_competitive)
        val localFpsTag = context.getString(R.string.tag_fps)
        val localMultiTag = context.getString(R.string.tag_multiplayer)
        val isCompetitive = targetGame?.tagList?.any {
            it.equals("FPS", ignoreCase = true) ||
                it.equals("Competitive", ignoreCase = true) ||
                it.equals("Multiplayer", ignoreCase = true) ||
                it.equals(localFpsTag, ignoreCase = true) ||
                it.equals(localCompTag, ignoreCase = true) ||
                it.equals(localMultiTag, ignoreCase = true)
        } == true

        val scaleAdvice = when {
            isCompetitive && ramGbNum >= 6.0 ->
                context.getString(R.string.ai_local_scale_comp)
            ramGbNum >= 7.5 && stats.cpuCores >= 8 ->
                context.getString(R.string.ai_local_scale_flagship_fmt, resText)
            ramGbNum >= 4.5 && stats.cpuCores >= 6 ->
                context.getString(R.string.ai_local_scale_mid_fmt, resText)
            else ->
                context.getString(R.string.ai_local_scale_low)
        }

        val targetHz = when {
            stats.screenRefreshRateHz <= 0 -> na
            isCompetitive && stats.screenRefreshRateHz >= 90 ->
                context.getString(R.string.unit_hz_fmt, stats.screenRefreshRateHz)
            stats.screenRefreshRateHz > 60 ->
                "60–${context.getString(R.string.unit_hz_fmt, stats.screenRefreshRateHz)}"
            else ->
                context.getString(R.string.unit_hz_fmt, stats.screenRefreshRateHz)
        }

        val tempStr = if (stats.batteryTempC > 0f) String.format(locale, "%.1f", stats.batteryTempC) else na
        val thermalLine = when {
            stats.batteryTempC >= 39f && stats.isCharging ->
                context.getString(R.string.ai_local_thermal_alert_charging_fmt, tempStr)
            stats.batteryTempC >= 38f ->
                context.getString(R.string.ai_local_thermal_warm_fmt, tempStr)
            stats.batteryTempC > 0f ->
                context.getString(R.string.ai_local_thermal_cool_fmt, tempStr, targetHz)
            else ->
                context.getString(
                    R.string.ai_local_thermal_unknown_fmt,
                    if (stats.screenRefreshRateHz > 0) {
                        context.getString(R.string.unit_hz_fmt, stats.screenRefreshRateHz)
                    } else na
                )
        }

        val ramAdvice = when {
            stats.freeRamPercent in 1..22 ->
                context.getString(R.string.ai_local_ram_tight_fmt, stats.freeRamPercent, ramGb)
            else ->
                context.getString(R.string.ai_local_ram_ample_fmt, stats.freeRamPercent, ramGb)
        }

        val gameHistoryLine = when {
            targetGame != null && targetGame.sessionCount > 0 -> {
                val histTemp = if (targetGame.peakTempRecorded > 0f) {
                    "${String.format(locale, "%.1f", targetGame.peakTempRecorded)}°C"
                } else na
                val histPing = if (targetGame.avgLatencyRecorded > 0) {
                    context.getString(R.string.unit_ms_compact_fmt, targetGame.avgLatencyRecorded)
                } else na
                context.getString(
                    R.string.ai_local_hist_game_fmt,
                    targetGame.displayName,
                    targetGame.minRamRecorded,
                    histTemp,
                    histPing
                )
            }
            sessions.isNotEmpty() -> {
                val avgScore = sessions.take(5).map { it.overallScore }.average().roundToInt()
                val avgPing = sessions.take(5).map { it.avgLatencyMs }.filter { it > 0 }.takeIf { it.isNotEmpty() }?.average()?.roundToInt() ?: stats.networkLatencyMs
                val pingLabel = if (avgPing > 0) context.getString(R.string.unit_ms_compact_fmt, avgPing) else na
                val lossClause = if (stats.packetLossPercent > 0f) {
                    context.getString(R.string.ai_local_hist_loss_fmt, String.format(locale, "%.0f", stats.packetLossPercent))
                } else ""
                context.getString(R.string.ai_local_hist_recent_fmt, avgScore, pingLabel, lossClause)
            }
            else -> {
                val livePing = if (stats.networkLatencyMs > 0) {
                    context.getString(R.string.unit_ms_compact_fmt, stats.networkLatencyMs)
                } else {
                    context.getString(R.string.ai_idle_status)
                }
                context.getString(R.string.ai_local_hist_empty_fmt, livePing)
            }
        }

        val inGameClause = targetGame?.let { context.getString(R.string.ai_local_in_game_fmt, it.displayName) } ?: ""
        return context.getString(
            R.string.ai_local_hw_output_fmt,
            stats.gpuRenderer.ifBlank { na },
            inGameClause,
            scaleAdvice,
            thermalLine,
            ramAdvice,
            gameHistoryLine
        )
    }

    private fun buildLocalSessionBrief(
        session: GameSession,
        gameHistory: List<GameSession>
    ): String {
        val locale = Locale.getDefault()
        val na = context.getString(R.string.val_unavailable)
        val candidates = buildList {
            if (session.pingScore > 0) add(context.getString(R.string.ai_session_factor_ping_fmt, session.pingScore) to session.pingScore)
            add(context.getString(R.string.ai_session_factor_mem_fmt, session.memoryScore) to session.memoryScore)
            if (session.tempScore > 0) add(context.getString(R.string.ai_session_factor_temp_fmt, session.tempScore) to session.tempScore)
        }
        val lowestPair = candidates.minBy { it.second }

        val prevSession = gameHistory.firstOrNull { it.id != session.id }
        val deltaNote = if (prevSession != null) {
            val diff = session.overallScore - prevSession.overallScore
            when {
                diff > 3 -> context.getString(R.string.ai_session_delta_up_fmt, diff, session.gameTitle)
                diff < -3 -> context.getString(R.string.ai_session_delta_down_fmt, kotlin.math.abs(diff))
                else -> context.getString(R.string.ai_session_delta_steady)
            }
        } else {
            context.getString(R.string.ai_session_delta_baseline_fmt, session.gameTitle)
        }

        val fixStep = when {
            session.tempScore in 1..74 && session.tempScore <= session.memoryScore && (session.pingScore <= 0 || session.tempScore <= session.pingScore) ->
                context.getString(R.string.ai_session_fix_temp)
            session.memoryScore < 75 && (session.pingScore <= 0 || session.memoryScore <= session.pingScore) ->
                context.getString(R.string.ai_session_fix_mem)
            session.pingScore in 1..74 ->
                context.getString(R.string.ai_session_fix_ping_fmt, session.pingJitterMs)
            else -> {
                val latencyClause = if (session.avgLatencyMs > 0) {
                    context.getString(R.string.ai_session_fix_latency_clause_fmt, session.avgLatencyMs)
                } else ""
                context.getString(R.string.ai_session_fix_balanced_fmt, latencyClause)
            }
        }

        val peakTempText = if (session.peakBatteryTempC > 0f) {
            "${String.format(locale, "%.1f", session.peakBatteryTempC)}°C"
        } else na

        val pingText = if (session.avgLatencyMs > 0) {
            context.getString(R.string.ai_session_ping_val_fmt, session.avgLatencyMs, session.pingJitterMs)
        } else na

        return context.getString(
            R.string.ai_session_output_fmt,
            lowestPair.first,
            deltaNote,
            peakTempText,
            session.minFreeRamPercent,
            pingText,
            fixStep
        )
    }

    private fun buildLocalQuestionAnswer(
        question: String,
        stats: LiveDeviceStats,
        targetGame: GameItem?,
        sessions: List<GameSession>
    ): String {
        val locale = Locale.getDefault()
        val q = question.lowercase(Locale.US)
        val ramGb = String.format(locale, "%.1f", stats.totalRamBytes / (1024.0 * 1024.0 * 1024.0))
        val na = context.getString(R.string.val_unavailable)

        return when {
            listOf("ping", "network", "wifi", "jitter", "latency").any { q.contains(it) } -> {
                val recentAvgPing = sessions.take(5).map { it.avgLatencyMs }.filter { it > 0 }.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
                val currentPing = if (stats.networkLatencyMs > 0) {
                    context.getString(R.string.unit_ms_compact_fmt, stats.networkLatencyMs)
                } else {
                    context.getString(R.string.ai_idle_status)
                }
                val lossPct = String.format(locale, "%.0f", stats.packetLossPercent)
                val recentClause = recentAvgPing?.let { context.getString(R.string.ai_qa_ping_recent_fmt, it) } ?: ""
                context.getString(R.string.ai_qa_ping_out_fmt, currentPing, lossPct, recentClause)
            }
            listOf("fps", "lag", "stutter", "drop", "frame").any { q.contains(it) } -> {
                val likelyCause = when {
                    stats.batteryTempC >= 38.5f ->
                        context.getString(R.string.ai_qa_fps_temp_fmt, String.format(locale, "%.1f", stats.batteryTempC))
                    stats.freeRamPercent < 25 ->
                        context.getString(R.string.ai_qa_fps_ram_fmt, stats.freeRamPercent, ramGb)
                    else ->
                        context.getString(R.string.ai_qa_fps_default_fmt, stats.gpuRenderer.ifBlank { na })
                }
                val targetCap = when {
                    stats.screenRefreshRateHz >= 90 && stats.batteryTempC < 37f ->
                        stats.screenRefreshRateHz.toString()
                    stats.screenRefreshRateHz > 0 ->
                        stats.screenRefreshRateHz.coerceAtMost(60).toString()
                    else -> na
                }
                context.getString(R.string.ai_qa_fps_out_fmt, likelyCause, targetCap, stats.freeRamPercent)
            }
            listOf("heat", "temp", "hot", "warm", "throttl").any { q.contains(it) } -> {
                val tempLabel = if (stats.batteryTempC > 0f) {
                    "${String.format(locale, "%.1f", stats.batteryTempC)}°C"
                } else {
                    context.getString(R.string.ai_qa_heat_not_reporting)
                }
                val chargingLabel = if (stats.isCharging) {
                    context.getString(R.string.status_on)
                } else {
                    context.getString(R.string.status_off)
                }
                context.getString(R.string.ai_qa_heat_out_fmt, tempLabel, chargingLabel)
            }
            listOf("battery", "drain", "power", "eco").any { q.contains(it) } -> {
                val refreshText = if (stats.screenRefreshRateHz > 0) {
                    context.getString(R.string.unit_hz_fmt, stats.screenRefreshRateHz)
                } else na
                val batteryText = if (stats.batteryLevel > 0) "${stats.batteryLevel}%" else na
                context.getString(R.string.ai_qa_battery_out_fmt, refreshText, batteryText)
            }
            else -> buildLocalHardwareAdvice(stats, targetGame, sessions)
        }
    }

    fun analyzeReflexProgress(
        drillLabel: String,
        scores: List<ReflexScore>,
        bestMs: Long?,
        avgMs: Long?,
        isSeconds: Boolean
    ): String {
        if (scores.isEmpty() || bestMs == null || avgMs == null) {
            return context.getString(R.string.ai_reflex_need_more_fmt, drillLabel)
        }
        val locale = Locale.getDefault()
        val fmt: (Long) -> String = { ms ->
            if (isSeconds) {
                context.getString(R.string.unit_seconds_compact_fmt, String.format(locale, "%.2f", ms / 1000f))
            } else {
                context.getString(R.string.unit_ms_fmt, ms)
            }
        }
        val values = scores.map { it.scoreValueMs.toDouble() }
        val mean = values.average()
        val stdDev = if (values.size >= 2) {
            sqrt(values.sumOf { (it - mean) * (it - mean) } / values.size).roundToInt()
        } else 0

        val consistency = when {
            values.size < 3 -> context.getString(R.string.ai_reflex_keep_logging)
            (!isSeconds && stdDev <= 22) || (isSeconds && stdDev <= 450) ->
                context.getString(R.string.ai_reflex_steady_fmt, fmt(stdDev.toLong()))
            else ->
                context.getString(R.string.ai_reflex_spread_fmt, fmt(stdDev.toLong()))
        }

        val nextTarget = if (isSeconds) {
            (bestMs * 0.94).roundToInt().coerceAtLeast(1800).toLong()
        } else {
            (bestMs - 10).coerceAtLeast(145)
        }

        return context.getString(
            R.string.ai_reflex_output_fmt,
            consistency,
            fmt(bestMs),
            fmt(avgMs),
            fmt(nextTarget)
        )
    }
}
