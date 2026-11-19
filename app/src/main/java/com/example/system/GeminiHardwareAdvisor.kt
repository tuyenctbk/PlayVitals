package com.example.system

import android.util.Log
import com.example.BuildConfig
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
    val displayName: String,
    val badgeLabel: String,
    val description: String
) {
    LOCAL_SMART(
        displayName = "On-Device Smart Engine",
        badgeLabel = "ON-DEVICE FREE",
        description = "100% free & offline. Uses your hardware specs, thermal headroom, and recorded Room session trends."
    ),
    BYOK_GEMINI(
        displayName = "BYOK Gemini Cloud",
        badgeLabel = "BYOK GEMINI",
        description = "Uses your personal Google AI Studio Gemini API key. Automatically falls back on-device if rate-limited or offline."
    )
}

enum class ByokModelTier(
    val modelId: String,
    val displayName: String,
    val quotaNote: String
) {
    FLASH_LITE(
        modelId = "gemini-2.5-flash-lite",
        displayName = "Gemini 2.5 Flash-Lite",
        quotaNote = "Lowest token & RPM usage (recommended for free tier)"
    ),
    FLASH(
        modelId = "gemini-2.5-flash",
        displayName = "Gemini 2.5 Flash",
        quotaNote = "Deeper reasoning & diagnostics"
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

class GeminiHardwareAdvisor {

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
        val localResult = buildLocalHardwareAdvice(stats, targetGame, sessions)
        if (config.mode == AiEngineMode.LOCAL_SMART) {
            return@withContext AiAdviceResult(
                text = localResult,
                sourceLabel = AiEngineMode.LOCAL_SMART.badgeLabel,
                isFromCloud = false
            )
        }

        val apiKey = config.effectiveApiKey
        if (apiKey.isBlank()) {
            return@withContext AiAdviceResult(
                text = localResult,
                sourceLabel = AiEngineMode.LOCAL_SMART.badgeLabel,
                isFromCloud = false,
                isFallback = true,
                fallbackReason = "No Gemini BYOK key configured — showing On-Device Smart Engine analysis."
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

        val prompt = """
            You are an Android Mobile Gaming Performance Engineer.
            Analyze these real device vitals and history:
            - Hardware/GPU: ${stats.gpuRenderer}
            - CPU Cores: ${stats.cpuCores} | Display: ${stats.screenResolution} @ ${stats.screenRefreshRateHz} Hz
            - RAM: $ramGb GB total (${stats.freeRamPercent}% currently free)
            - Battery: ${stats.batteryLevel}% (Temp: ${if (stats.batteryTempC > 0f) String.format(Locale.US, "%.1f°C", stats.batteryTempC) else "sensor N/A"}, charging=${stats.isCharging})
            - Network: ${if (stats.networkLatencyMs > 0) "${stats.networkLatencyMs}ms RTT" else "offline/idle"}, loss ${String.format(Locale.US, "%.0f%%", stats.packetLossPercent)}
            - $gameContext

            Reply in 4 concise, plain-text bullet points starting with '• ' (no markdown **bold** or # headers):
            • Graphics & Render Scale
            • Frame Rate Cap & Thermal Plan
            • Memory & Background Pipeline
            • Session / Network Tip
        """.trimIndent()

        val cacheKey = "hw:${targetGame?.packageName ?: "all"}:${config.modelTier.modelId}:${stats.freeRamPercent / 10}:${stats.batteryTempC.roundToInt() / 2}"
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
        val localBrief = buildLocalSessionBrief(session, gameHistory)
        if (config.mode == AiEngineMode.LOCAL_SMART) {
            return@withContext AiAdviceResult(
                text = localBrief,
                sourceLabel = AiEngineMode.LOCAL_SMART.badgeLabel,
                isFromCloud = false
            )
        }

        val apiKey = config.effectiveApiKey
        if (apiKey.isBlank()) {
            return@withContext AiAdviceResult(
                text = localBrief,
                sourceLabel = AiEngineMode.LOCAL_SMART.badgeLabel,
                isFromCloud = false,
                isFallback = true,
                fallbackReason = "Add a Gemini BYOK key for cloud generative coaching — showing On-Device Coach."
            )
        }

        val mins = (session.durationMillis / 60000L).coerceAtLeast(1)
        val prompt = """
            You are an Android Gaming Telemetry Coach reviewing a finished match.
            Game: ${session.gameTitle} (${mins}m duration)
            Hardware: ${stats.gpuRenderer}, ${stats.cpuCores} cores, ${stats.screenRefreshRateHz} Hz
            Session Metrics:
            - Overall Score: ${session.overallScore}/100
            - Ping Score: ${session.pingScore}/100 (Avg ${session.avgLatencyMs}ms, Jitter ${session.pingJitterMs}ms)
            - Memory Score: ${session.memoryScore}/100 (Lowest Free RAM: ${session.minFreeRamPercent}%)
            - Thermal Score: ${session.tempScore}/100 (Peak Temp: ${String.format(Locale.US, "%.1f°C", session.peakBatteryTempC)})
            Prior sessions for this game: ${gameHistory.size}

            Give a crisp 3-bullet plain-text post-match debrief starting with '• ' (no markdown symbols):
            • Primary Bottleneck
            • What Stayed Strong
            • 2-Step Fix Before Next Match
        """.trimIndent()

        val cacheKey = "session:${session.id}:${session.overallScore}:${config.modelTier.modelId}"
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
        val cleanQuestion = question.trim()
        val localAnswer = buildLocalQuestionAnswer(cleanQuestion, stats, targetGame, sessions)

        if (config.mode == AiEngineMode.LOCAL_SMART) {
            return@withContext AiAdviceResult(
                text = localAnswer,
                sourceLabel = AiEngineMode.LOCAL_SMART.badgeLabel,
                isFromCloud = false
            )
        }

        if (config.effectiveApiKey.isBlank()) {
            return@withContext AiAdviceResult(
                text = localAnswer,
                sourceLabel = AiEngineMode.LOCAL_SMART.badgeLabel,
                isFromCloud = false,
                isFallback = true,
                fallbackReason = "No Gemini BYOK key configured — answered locally."
            )
        }

        val ramGb = String.format(Locale.US, "%.1f", stats.totalRamBytes / (1024.0 * 1024.0 * 1024.0))
        val prompt = """
            You are PlayVitals AI Coach on Android.
            Device: ${stats.gpuRenderer}, $ramGb GB RAM (${stats.freeRamPercent}% free), ${stats.cpuCores} cores, ${stats.screenRefreshRateHz} Hz, temp=${String.format(Locale.US, "%.1f°C", stats.batteryTempC)}, ping=${stats.networkLatencyMs}ms.
            ${targetGame?.let { "Selected game: ${it.displayName} (tags=${it.tagsCsv})" } ?: ""}
            User Question: "$cleanQuestion"
            Answer directly in 3 short plain-text sentences or '• ' bullets grounded in the user's real device numbers. No markdown stars or headers.
        """.trimIndent()

        val cacheKey = "qa:${cleanQuestion.lowercase(Locale.US)}:${targetGame?.packageName ?: "none"}:${config.modelTier.modelId}"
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
                message = "Key looks too short. Paste a valid Google AI Studio key starting with AIza..."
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

            val url = "https://generativelanguage.googleapis.com/v1beta/models/${modelTier.modelId}:generateContent?key=$trimmed"
            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                when {
                    response.isSuccessful -> ByokKeyTestResult(
                        isValid = true,
                        message = "Connected to ${modelTier.displayName}! BYOK key verified."
                    )
                    response.code == 400 || response.code == 401 || response.code == 403 -> ByokKeyTestResult(
                        isValid = false,
                        message = "Key rejected by Google AI (HTTP ${response.code}). Check key permissions or typos."
                    )
                    response.code == 429 -> ByokKeyTestResult(
                        isValid = true,
                        message = "Key recognized, but rate limit / quota reached right now (HTTP 429). PlayVitals will fall back on-device automatically."
                    )
                    else -> ByokKeyTestResult(
                        isValid = false,
                        message = "Unexpected response (HTTP ${response.code})."
                    )
                }
            }
        } catch (e: Exception) {
            ByokKeyTestResult(
                isValid = false,
                message = "Network error while checking key: ${e.localizedMessage ?: "Offline"}"
            )
        }
    }

    private fun callGeminiOrFallback(
        cacheKey: String,
        prompt: String,
        config: AiEngineConfig,
        localFallbackText: String
    ): AiAdviceResult {
        val now = System.currentTimeMillis()
        responseCache[cacheKey]?.let { cached ->
            if (now - cached.timestampMs < cacheTtlMs) {
                return AiAdviceResult(
                    text = cached.text,
                    sourceLabel = "${config.modelTier.displayName} • Cached",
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

            val url = "https://generativelanguage.googleapis.com/v1beta/models/${config.modelTier.modelId}:generateContent?key=$apiKey"
            val httpRequest = Request.Builder()
                .url(url)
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
                            sourceLabel = "${config.modelTier.displayName} • BYOK",
                            isFromCloud = true
                        )
                    }
                }

                val reason = when (response.code) {
                    400, 401, 403 -> "BYOK key rejected (HTTP ${response.code}) — switched to On-Device Smart Engine."
                    429 -> "BYOK quota/rate limit reached (HTTP 429) — showing On-Device Smart Engine."
                    in 500..599 -> "Gemini service temporarily busy (${response.code}) — showing On-Device Smart Engine."
                    else -> "Cloud request failed (${response.code}) — showing On-Device Smart Engine."
                }
                Log.w("GeminiAdvisor", reason)
                AiAdviceResult(
                    text = localFallbackText,
                    sourceLabel = AiEngineMode.LOCAL_SMART.badgeLabel,
                    isFromCloud = false,
                    isFallback = true,
                    fallbackReason = reason
                )
            }
        } catch (e: Exception) {
            Log.e("GeminiAdvisor", "Gemini API request failed", e)
            AiAdviceResult(
                text = localFallbackText,
                sourceLabel = AiEngineMode.LOCAL_SMART.badgeLabel,
                isFromCloud = false,
                isFallback = true,
                fallbackReason = "Offline or timeout — showing On-Device Smart Engine."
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
        val ramGbNum = stats.totalRamBytes / (1024.0 * 1024.0 * 1024.0)
        val ramGb = String.format(Locale.US, "%.1f", ramGbNum)
        val isCompetitive = targetGame?.tagList?.any {
            it.equals("FPS", ignoreCase = true) ||
                it.equals("Competitive", ignoreCase = true) ||
                it.equals("Multiplayer", ignoreCase = true)
        } == true

        val scaleAdvice = when {
            isCompetitive && ramGbNum >= 6.0 ->
                "Medium/Balanced shaders at 90% scale so frame times stay locked instead of dropping during gunfights."
            ramGbNum >= 7.5 && stats.cpuCores >= 8 ->
                "100% native resolution (${stats.screenResolution}) with High textures and Soft shadows."
            ramGbNum >= 4.5 && stats.cpuCores >= 6 ->
                "85–90% render scale (${stats.screenResolution}) with Medium textures and Low shadows."
            else ->
                "75% render scale with Low shadows, MSAA off, and Foliage minimal."
        }

        val thermalLine = when {
            stats.batteryTempC >= 39f && stats.isCharging ->
                "Thermal Alert (${String.format(Locale.US, "%.1f°C", stats.batteryTempC)} while charging): unplug charger and cap FPS to 60 Hz to halt GPU throttle."
            stats.batteryTempC >= 38f ->
                "Device is already warm (${String.format(Locale.US, "%.1f°C", stats.batteryTempC)}): step down one FPS tier (60 Hz) and drop shadows to Low."
            stats.batteryTempC > 0f ->
                "Thermals are cool (${String.format(Locale.US, "%.1f°C", stats.batteryTempC)}): safe to push ${if (isCompetitive && stats.screenRefreshRateHz >= 90) "${stats.screenRefreshRateHz} Hz" else "60–${stats.screenRefreshRateHz} Hz"}; enable Auto Eco Limiter below 25% battery."
            else ->
                "Target ${if (ramGbNum >= 6.0) stats.screenRefreshRateHz else 60} Hz frame cap and keep Eco Refresh Limiter ready for long sessions."
        }

        val ramAdvice = when {
            stats.freeRamPercent in 1..22 ->
                "Free RAM is tight (${stats.freeRamPercent}% of $ramGb GB). Run Turbo Boost & close background browsers before launching."
            else ->
                "${stats.freeRamPercent}% of $ramGb GB RAM currently free — ample headroom for texture streaming."
        }

        val gameHistoryLine = when {
            targetGame != null && targetGame.sessionCount > 0 ->
                "${targetGame.displayName} history: min ${targetGame.minRamRecorded}% free RAM, peak ${String.format(Locale.US, "%.1f°C", targetGame.peakTempRecorded)}, avg ${targetGame.avgLatencyRecorded}ms ping."
            sessions.isNotEmpty() -> {
                val avgScore = sessions.take(5).map { it.overallScore }.average().roundToInt()
                val avgPing = sessions.take(5).map { it.avgLatencyMs }.filter { it > 0 }.takeIf { it.isNotEmpty() }?.average()?.roundToInt() ?: stats.networkLatencyMs
                "Recent 5-session average score is $avgScore/100 (avg ${avgPing}ms RTT${if (stats.packetLossPercent > 0f) ", ${String.format(Locale.US, "%.0f%%", stats.packetLossPercent)} packet loss" else ""})."
            }
            else ->
                "Live ping is ${if (stats.networkLatencyMs > 0) "${stats.networkLatencyMs}ms" else "idle"}. Keep Game HUD enabled on first launch to build per-game tuning telemetry."
        }

        return """
            • Graphics & Scale: For ${stats.gpuRenderer}${targetGame?.let { " in ${it.displayName}" } ?: ""}, use $scaleAdvice
            • Frame Rate & Thermals: $thermalLine
            • Memory Pipeline: $ramAdvice
            • Telemetry Insight: $gameHistoryLine
        """.trimIndent()
    }

    private fun buildLocalSessionBrief(
        session: GameSession,
        gameHistory: List<GameSession>
    ): String {
        val lowestPair = listOf(
            "Ping stability (${session.pingScore}/100)" to session.pingScore,
            "Memory headroom (${session.memoryScore}/100)" to session.memoryScore,
            "Thermal control (${session.tempScore}/100)" to session.tempScore
        ).minBy { it.second }

        val prevSession = gameHistory.firstOrNull { it.id != session.id }
        val deltaNote = if (prevSession != null) {
            val diff = session.overallScore - prevSession.overallScore
            when {
                diff > 3 -> "Up +$diff pts vs your last ${session.gameTitle} run."
                diff < -3 -> "Down ${kotlin.math.abs(diff)} pts vs your previous run."
                else -> "Consistent within ±3 pts of your last run."
            }
        } else {
            "Baseline session logged for ${session.gameTitle}."
        }

        val fixStep = when {
            session.tempScore <= session.memoryScore && session.tempScore <= session.pingScore && session.tempScore < 75 ->
                "Drop shadows/effects one notch and remove bulky cases or avoid charging while playing to shave 2–4°C."
            session.memoryScore <= session.pingScore && session.memoryScore < 75 ->
                "Enable Game Mode > Clear Memory before launching so free RAM stays above 30% during map loads."
            session.pingScore < 75 ->
                "High jitter (${session.pingJitterMs}ms) hurt stability — switch to 5 GHz Wi-Fi or move closer to the router before ranked matches."
            else ->
                "Hardware pacing looked balanced across CPU, memory, and network — you have room to test higher textures or ${session.avgLatencyMs}ms low-latency play."
        }

        return """
            • Limiting Factor: ${lowestPair.first} pulled the run down most. $deltaNote
            • Session Telemetry: Peak ${String.format(Locale.US, "%.1f°C", session.peakBatteryTempC)}, lowest free RAM ${session.minFreeRamPercent}%, avg ping ${session.avgLatencyMs}ms (±${session.pingJitterMs}ms jitter).
            • Before Next Match: $fixStep
        """.trimIndent()
    }

    private fun buildLocalQuestionAnswer(
        question: String,
        stats: LiveDeviceStats,
        targetGame: GameItem?,
        sessions: List<GameSession>
    ): String {
        val q = question.lowercase(Locale.US)
        val ramGb = String.format(Locale.US, "%.1f", stats.totalRamBytes / (1024.0 * 1024.0 * 1024.0))

        return when {
            listOf("fps", "lag", "stutter", "drop", "frame").any { q.contains(it) } -> {
                val likelyCause = when {
                    stats.batteryTempC >= 38.5f -> "Thermal throttling (${String.format(Locale.US, "%.1f°C", stats.batteryTempC)}) is likely capping GPU clocks."
                    stats.freeRamPercent < 25 -> "Low free memory (${stats.freeRamPercent}% free of $ramGb GB) triggers background paging stutters."
                    else -> "Lowering shadows and post-processing below Ultra usually eliminates 1% low frame drops on ${stats.gpuRenderer}."
                }
                """
                    • Frame-Drop Check: $likelyCause
                    • Target Cap: Lock frame rate to ${if (stats.screenRefreshRateHz >= 90 && stats.batteryTempC < 37f) "${stats.screenRefreshRateHz}" else "60"} fps rather than "Uncapped" so GPU heat builds slower.
                    • Quick Win: Use Turbo Boost in Dashboard and keep Game HUD on to spot RAM dips under ${stats.freeRamPercent}%.
                """.trimIndent()
            }
            listOf("heat", "temp", "hot", "warm", "throttl").any { q.contains(it) } -> {
                """
                    • Live Thermal Readout: Battery is currently ${if (stats.batteryTempC > 0f) String.format(Locale.US, "%.1f°C", stats.batteryTempC) else "not reporting"} (charging=${stats.isCharging}).
                    • Safe Range: Keep sessions under 39°C; sustained 41°C+ causes Android thermal governors to cut CPU/GPU clocks.
                    • Cooling Moves: Never fast-charge while gaming, turn Auto Eco Refresh Limiter ON, and lower screen brightness by ~15%.
                """.trimIndent()
            }
            listOf("ping", "lag", "network", "wifi", "jitter", "ms", "latency").any { q.contains(it) } -> {
                val recentAvgPing = sessions.take(5).map { it.avgLatencyMs }.filter { it > 0 }.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
                """
                    • Live Network Vitals: Current RTT is ${if (stats.networkLatencyMs > 0) "${stats.networkLatencyMs}ms" else "idle"} with ${String.format(Locale.US, "%.0f%%", stats.packetLossPercent)} packet loss${recentAvgPing?.let { " (recent avg ${it}ms)" } ?: ""}.
                    • Jitter Reduction: Switch from 2.4 GHz Wi-Fi (shared with Bluetooth) to 5 GHz Wi-Fi, or disable background cloud photo sync during ranked games.
                    • Match Check: Watch the live Dashboard 2-min ping waveform for spikes above 100ms before queueing.
                """.trimIndent()
            }
            listOf("battery", "drain", "power", "eco").any { q.contains(it) } -> {
                """
                    • Refresh vs Power: Your display runs at ${stats.screenRefreshRateHz} Hz and battery is at ${stats.batteryLevel}%. Stepping in-game FPS from ${stats.screenRefreshRateHz} Hz to 60 Hz saves roughly 18–25% battery per hour.
                    • Smart Limiter: Enable Auto Eco Refresh Rate Limiter in HUD Settings so PlayVitals shifts to Eco 60 Hz when battery drops low.
                    • GPU Load: Lowering render scale to 85% reduces GPU wattage noticeably with minimal sharpness loss.
                """.trimIndent()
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
            return "Complete 3+ $drillLabel runs so the on-device coach can analyze your consistency and reaction trend."
        }
        val fmt: (Long) -> String = { ms ->
            if (isSeconds) String.format(Locale.US, "%.2fs", ms / 1000f) else "$ms ms"
        }
        val values = scores.map { it.scoreValueMs.toDouble() }
        val mean = values.average()
        val stdDev = if (values.size >= 2) {
            sqrt(values.sumOf { (it - mean) * (it - mean) } / values.size).roundToInt()
        } else 0

        val consistency = when {
            values.size < 3 -> "Keep logging runs to measure shot-to-shot consistency."
            (!isSeconds && stdDev <= 22) || (isSeconds && stdDev <= 450) ->
                "Lock-solid consistency (±${fmt(stdDev.toLong())} spread) — your muscle memory is steady."
            else ->
                "Spread is ±${fmt(stdDev.toLong())}. Focus on smooth posture and finger hover distance rather than forcing speed."
        }

        val nextTarget = if (isSeconds) {
            (bestMs * 0.94).roundToInt().coerceAtLeast(1800).toLong()
        } else {
            (bestMs - 10).coerceAtLeast(145)
        }

        return "$consistency Best: ${fmt(bestMs)} • Avg: ${fmt(avgMs)}. Next milestone target: ${fmt(nextTarget)}."
    }
}
