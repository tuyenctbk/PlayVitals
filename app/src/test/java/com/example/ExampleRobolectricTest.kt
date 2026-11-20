package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.GameSession
import com.example.system.AiEngineConfig
import com.example.system.AiEngineMode
import com.example.system.ExportReportHelper
import com.example.system.GeminiHardwareAdvisor
import com.example.system.LiveDeviceStats
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("PlayVitals", appName)
    }

    @Test
    fun `local smart advisor generates hardware advice and routes ping lag correctly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val advisor = GeminiHardwareAdvisor(context)
        val stats = LiveDeviceStats(
            freeRamBytes = 3L * 1024L * 1024L * 1024L,
            totalRamBytes = 8L * 1024L * 1024L * 1024L,
            freeRamPercent = 37,
            batteryLevel = 82,
            batteryTempC = 34.5f,
            isCharging = false,
            networkLatencyMs = 24,
            packetLossPercent = 0f,
            screenRefreshRateHz = 120,
            cpuCores = 8,
            screenResolution = "1080 x 2400",
            gpuRenderer = "Test SoC"
        )
        val result = advisor.getHardwareOptimizationTips(
            stats = stats,
            targetGame = null,
            sessions = emptyList(),
            config = AiEngineConfig(mode = AiEngineMode.LOCAL_SMART)
        )
        assertFalse(result.isFromCloud)
        assertTrue(result.text.isNotBlank())
        assertTrue(result.text.contains("Test SoC"))

        val pingLagAnswer = advisor.askPerformanceQuestion(
            question = "Why do I have ping lag spikes?",
            stats = stats,
            config = AiEngineConfig(mode = AiEngineMode.LOCAL_SMART)
        )
        assertTrue(pingLagAnswer.text.contains("24ms") || pingLagAnswer.text.contains("RTT"))
    }

    @Test
    fun `formatted strings with percent literals work across non-English locales`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val locales = listOf(
            Locale.forLanguageTag("ar"),
            Locale.forLanguageTag("cs"),
            Locale.forLanguageTag("da"),
            Locale.forLanguageTag("de"),
            Locale.forLanguageTag("el"),
            Locale.forLanguageTag("es"),
            Locale.forLanguageTag("fi"),
            Locale.forLanguageTag("fr"),
            Locale.forLanguageTag("hi"),
            Locale.forLanguageTag("hu"),
            Locale.forLanguageTag("in"),
            Locale.forLanguageTag("it"),
            Locale.forLanguageTag("iw"),
            Locale.forLanguageTag("ja"),
            Locale.forLanguageTag("ko"),
            Locale.forLanguageTag("ms"),
            Locale.forLanguageTag("nb"),
            Locale.forLanguageTag("nl"),
            Locale.forLanguageTag("pl"),
            Locale.forLanguageTag("pt"),
            Locale.forLanguageTag("ro"),
            Locale.forLanguageTag("ru"),
            Locale.forLanguageTag("sv"),
            Locale.forLanguageTag("th"),
            Locale.forLanguageTag("tr"),
            Locale.forLanguageTag("uk"),
            Locale.forLanguageTag("vi"),
            Locale.forLanguageTag("zh-CN"),
            Locale.forLanguageTag("zh-TW")
        )
        for (locale in locales) {
            val cfg = Configuration(baseContext.resources.configuration).apply { setLocale(locale) }
            val locCtx = baseContext.createConfigurationContext(cfg)
            val storage = locCtx.getString(R.string.storage_usage_fmt, "64", "128", 50)
            assertTrue("Storage string invalid for $locale: $storage", storage.contains("64") && storage.contains("%"))
            val minRam = locCtx.getString(R.string.pdf_min_ram_fmt, 42)
            assertTrue("Min RAM string invalid for $locale: $minRam", minRam.contains("%"))
            val pingQa = locCtx.getString(R.string.ai_qa_ping_out_fmt, "24ms", "0", " (avg 22ms)")
            assertTrue("Ping QA string invalid for $locale: $pingQa", pingQa.contains("24ms") && pingQa.contains("%"))
        }
    }

    @Test
    fun `json report generation produces valid json with non-ascii game title`() {
        val session = GameSession(
            id = 42L,
            packageName = "com.example.testgame",
            gameTitle = "原神",
            startTime = 1700000000000L,
            durationMillis = 600_000L,
            avgLatencyMs = 28,
            pingJitterMs = 4,
            minFreeRamPercent = 45,
            peakBatteryTempC = 36.2f,
            overallScore = 88,
            pingScore = 92,
            memoryScore = 81,
            tempScore = 91,
            summaryText = "Stable session."
        )
        val rawJson = ExportReportHelper.generateJsonReport(session)
        val obj = JSONObject(rawJson)
        assertEquals("PV-42", obj.getString("reportId"))
        assertEquals("原神", obj.getString("gameTitle"))
        assertEquals(88, obj.getInt("overallScore"))
    }
}
