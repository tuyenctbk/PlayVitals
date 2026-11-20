package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.system.AiEngineMode
import com.example.system.GeminiHardwareAdvisor
import com.example.system.LiveDeviceStats
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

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
    fun `local smart advisor generates telemetry analysis without hardcoded fallbacks`() = runBlocking {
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
            pingJitterMs = 3,
            screenRefreshRateHz = 120
        )
        val result = advisor.analyzeDeviceAndGame(
            stats = stats,
            targetGame = null,
            sessions = emptyList(),
            forceRefresh = true
        )
        assertEquals(AiEngineMode.LOCAL_SMART, result.engineUsed)
        assertTrue(result.adviceText.isNotBlank())
    }
}
