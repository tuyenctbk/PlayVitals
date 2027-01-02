package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CrosshairColorPreset
import com.example.data.model.CrosshairStyle
import com.example.data.model.GameItem
import com.example.data.model.GameProfilePreset
import com.example.data.model.GameSession
import com.example.data.model.HudSettings
import com.example.data.model.HudVisualStyle
import com.example.data.model.ReflexScore
import com.example.data.model.ThemeMode
import com.example.system.AiEngineConfig
import com.example.system.AiEngineMode
import com.example.system.BreakReminderHelper
import com.example.system.DailyWarmupEvaluator
import com.example.system.DailyWarmupState
import com.example.system.ExportReportHelper
import com.example.system.FpsGameSensitivity
import com.example.system.GameCrosshairOverride
import com.example.system.GameCrosshairOverrides
import com.example.system.GameLibraryFilter
import com.example.system.GameSortMode
import com.example.system.GamingGoalsEvaluator
import com.example.system.GeminiHardwareAdvisor
import com.example.system.InsightsAnalytics
import com.example.system.LiveDeviceStats
import com.example.system.MilestoneBadgeId
import com.example.system.MilestoneBadgeState
import com.example.system.NetworkPingDiagnostics
import com.example.system.PreMatchReadiness
import com.example.system.ReadinessGrade
import com.example.system.ReflexAudioFeedback
import com.example.system.ScorecardImageGenerator
import com.example.system.SensitivityConverter
import com.example.system.SessionComparison
import com.example.system.ThermalBatteryAnalyzer
import com.example.system.ThermalSample
import com.example.system.ThermalTrend
import com.example.system.TrackingTargetEngine
import com.example.system.WarmupGrade
import com.example.system.WeeklyGoalsSummary
import com.example.system.WeeklyRecapImageGenerator
import com.example.viewmodel.GameModeState
import com.example.viewmodel.ReflexDrillType
import androidx.compose.ui.geometry.Offset
import com.example.system.FramePacingAnalyzer
import com.example.system.FramePacingSnapshot
import com.example.system.FrameStabilityGrade
import com.example.system.TouchHardwareAnalyzer
import com.example.system.TouchTier
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
            val d3 = String.format(locale, "%d", 3)
            val d5 = String.format(locale, "%d", 5)
            val d7 = String.format(locale, "%d", 7)
            val restoreConfirm = locCtx.getString(R.string.restore_confirm_body_fmt, 3, 5, 7)
            assertTrue("Restore confirm invalid for $locale: $restoreConfirm", restoreConfirm.contains(d3) && restoreConfirm.contains(d5) && restoreConfirm.contains(d7))
            val restoreDone = locCtx.getString(R.string.restore_success_fmt, 3, 5, 7)
            assertTrue("Restore success invalid for $locale: $restoreDone", restoreDone.contains(d3) && restoreDone.contains(d5) && restoreDone.contains(d7))
            val backupSaved = locCtx.getString(R.string.backup_saved_summary_fmt, 3, 5, 7)
            assertTrue("Backup saved invalid for $locale: $backupSaved", backupSaved.contains(d3) && backupSaved.contains(d5) && backupSaved.contains(d7))
            val rankingMeta = locCtx.getString(R.string.insights_ranking_meta_fmt, 5, "1h 20m")
            assertTrue("Ranking meta invalid for $locale: $rankingMeta", rankingMeta.contains(d5) && rankingMeta.contains("1h 20m"))
            val pillRam = locCtx.getString(R.string.hud_pill_ram_fmt, 42)
            assertTrue("HUD pill RAM invalid for $locale: $pillRam", pillRam.contains("%"))
            val gridshotAcc = locCtx.getString(R.string.gridshot_accuracy_fmt, 94)
            assertTrue("Gridshot acc invalid for $locale: $gridshotAcc", gridshotAcc.contains("%"))
            val gridshotSummary = locCtx.getString(R.string.gridshot_hits_summary_fmt, 58, 94)
            assertTrue("Gridshot summary invalid for $locale: $gridshotSummary", gridshotSummary.contains("%"))
            val deltaUp = locCtx.getString(R.string.insights_delta_up_fmt, 5)
            assertTrue("Delta up invalid for $locale: $deltaUp", deltaUp.contains(d5))
            val pingDiag = locCtx.getString(R.string.ping_diag_metrics_fmt, 7, 0)
            assertTrue("Ping diag metrics invalid for $locale: $pingDiag", pingDiag.contains("%"))
            val tempAlert = locCtx.getString(R.string.hud_alert_high_temp_fmt, "42.5")
            assertTrue("Temp alert invalid for $locale: $tempAlert", tempAlert.contains("42.5"))
            val pingAlert = locCtx.getString(R.string.hud_alert_ping_spike_fmt, 128)
            assertTrue("Ping alert invalid for $locale: $pingAlert", pingAlert.isNotBlank())
            val ramAlert = locCtx.getString(R.string.hud_alert_low_ram_fmt, 12)
            assertTrue("RAM alert invalid for $locale: $ramAlert", ramAlert.contains("%"))
            val compareVerdict = locCtx.getString(R.string.session_compare_verdict_better_fmt, 7)
            assertTrue("Compare verdict invalid for $locale: $compareVerdict", compareVerdict.contains(d7))
            val drainRate = locCtx.getString(R.string.thermal_drain_rate_fmt, "12.5")
            assertTrue("Drain rate invalid for $locale: $drainRate", drainRate.contains("12.5") && drainRate.contains("%"))
            val warmupProg = locCtx.getString(R.string.warmup_progress_fmt, 2, 3)
            assertTrue("Warmup progress invalid for $locale: $warmupProg", warmupProg.isNotBlank())
            val delBody = locCtx.getString(R.string.session_delete_confirm_body_fmt, "Apex")
            assertTrue("Delete body invalid for $locale: $delBody", delBody.contains("Apex"))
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

    @Test
    fun `per-game profile presets resolve expected HUD and Game Mode overrides`() {
        val globalHud = HudSettings(
            visualStyle = HudVisualStyle.GLASS_CYAN,
            backgroundOpacity = 0.8f,
            isAutoRefreshRateLimiterEnabled = false
        )

        val baseGame = GameItem(packageName = "com.test.shooter", title = "Arena Ops")
        val globalResolved = baseGame.resolveProfile(
            globalHud = globalHud,
            globalGameModeEnabled = true,
            globalClearRam = true,
            globalDnd = false,
            globalKeepAwake = true
        )
        assertEquals(GameProfilePreset.GLOBAL_DEFAULT, globalResolved.preset)
        assertEquals(HudVisualStyle.GLASS_CYAN, globalResolved.effectiveHudSettings.visualStyle)
        assertTrue(globalResolved.clearRamOnLaunch)
        assertFalse(globalResolved.enableDndOnLaunch)
        assertTrue(globalResolved.keepScreenAwake)
        assertFalse(globalResolved.startHudMinimized)

        val competitive = baseGame.copy(profilePreset = GameProfilePreset.COMPETITIVE.name).resolveProfile(
            globalHud = globalHud,
            globalGameModeEnabled = false,
            globalClearRam = false,
            globalDnd = false,
            globalKeepAwake = false
        )
        assertEquals(HudVisualStyle.CYBERPUNK_NEON, competitive.effectiveHudSettings.visualStyle)
        assertTrue(competitive.clearRamOnLaunch)
        assertTrue(competitive.enableDndOnLaunch)
        assertTrue(competitive.keepScreenAwake)
        assertFalse(competitive.effectiveHudSettings.isAutoRefreshRateLimiterEnabled)

        val batterySaver = baseGame.copy(profilePreset = GameProfilePreset.BATTERY_SAVER.name).resolveProfile(
            globalHud = globalHud,
            globalGameModeEnabled = true,
            globalClearRam = false,
            globalDnd = true,
            globalKeepAwake = true
        )
        assertEquals(HudVisualStyle.MINIMAL_DARK, batterySaver.effectiveHudSettings.visualStyle)
        assertTrue(batterySaver.effectiveHudSettings.isAutoRefreshRateLimiterEnabled)
        assertTrue(batterySaver.startHudMinimized)
        assertFalse(batterySaver.keepScreenAwake)

        val custom = baseGame.copy(
            profilePreset = GameProfilePreset.CUSTOM.name,
            customHudStyle = HudVisualStyle.AMBER_OVERDRIVE.name,
            hudStartMinimized = true,
            clearRamOnLaunch = false,
            dndOnLaunch = true,
            keepScreenAwake = null
        ).resolveProfile(
            globalHud = globalHud,
            globalGameModeEnabled = true,
            globalClearRam = true,
            globalDnd = false,
            globalKeepAwake = true
        )
        assertEquals(HudVisualStyle.AMBER_OVERDRIVE, custom.effectiveHudSettings.visualStyle)
        assertTrue(custom.startHudMinimized)
        assertFalse(custom.clearRamOnLaunch)
        assertTrue(custom.enableDndOnLaunch)
        assertTrue(custom.keepScreenAwake)
    }

    @Test
    fun `full local JSON backup round-trip preserves profiles, sessions, reflex scores, and settings`() {
        val hudSettings = HudSettings(
            isHudMasterEnabled = true,
            visualStyle = HudVisualStyle.AMBER_OVERDRIVE,
            themeMode = ThemeMode.DARK,
            backgroundOpacity = 0.85f,
            textSizeScale = 1.15f,
            warnLowRamThreshold = 18,
            warnHighTempThreshold = 42.5f,
            warnHighPingThreshold = 110,
            isLiveHudAlertsEnabled = false,
            isAutoRefreshRateLimiterEnabled = true,
            lowBatteryRefreshRateThreshold = 25,
            limitedRefreshRateHz = 60
        )
        val gameModeState = GameModeState(
            isGameModeEnabled = true,
            clearMemoryEnabled = true,
            doNotDisturbEnabled = true,
            keepScreenAwakeEnabled = false
        )
        val games = listOf(
            GameItem(
                packageName = "com.example.racer",
                title = "Apex Racer",
                tagsCsv = "Racing,120Hz",
                profilePreset = GameProfilePreset.CUSTOM.name,
                customHudStyle = HudVisualStyle.CYBERPUNK_NEON.name,
                hudStartMinimized = true,
                clearRamOnLaunch = true,
                dndOnLaunch = false,
                keepScreenAwake = true,
                totalPlaytimeMillis = 1_800_000L,
                sessionCount = 4
            )
        )
        val sessions = listOf(
            GameSession(
                id = 7L,
                packageName = "com.example.racer",
                gameTitle = "Apex Racer",
                startTime = 1710000000000L,
                durationMillis = 900_000L,
                avgLatencyMs = 21,
                pingJitterMs = 3,
                minFreeRamPercent = 40,
                peakBatteryTempC = 38.4f,
                overallScore = 91,
                pingScore = 95,
                memoryScore = 85,
                tempScore = 92,
                summaryText = "Locked frame pacing.",
                notes = "Played on 5GHz Wi-Fi with fan cooler",
                matchTagsCsv = "COOLER_ON,WIFI_5GHZ"
            )
        )
        val reflexScores = listOf(
            ReflexScore(
                id = 3L,
                drillType = "REACTION_SPEED",
                scoreValueMs = 194L,
                accuracyPercent = 100f,
                timestamp = 1710000050000L,
                rankBadge = "APEX"
            ),
            ReflexScore(
                id = 4L,
                drillType = "GRIDSHOT_PRECISION",
                scoreValueMs = 395L,
                accuracyPercent = 94.5f,
                timestamp = 1710000090000L,
                rankBadge = "PRO"
            )
        )

        val json = ExportReportHelper.buildFullBackupJson(
            sessions = sessions,
            games = games,
            reflexScores = reflexScores,
            hudSettings = hudSettings,
            gameModeState = gameModeState
        )

        val parsed = ExportReportHelper.parseFullBackupJson(json, HudSettings())
        assertNotNull(parsed)
        requireNotNull(parsed)
        assertEquals(ExportReportHelper.BACKUP_SCHEMA_VERSION, parsed.schemaVersion)
        assertEquals(HudVisualStyle.AMBER_OVERDRIVE, parsed.hudSettings?.visualStyle)
        assertEquals(ThemeMode.DARK, parsed.hudSettings?.themeMode)
        assertEquals(1.15f, parsed.hudSettings?.textSizeScale ?: 0f, 0.01f)
        assertEquals(110, parsed.hudSettings?.warnHighPingThreshold)
        assertEquals(false, parsed.hudSettings?.isLiveHudAlertsEnabled)
        assertEquals(true, parsed.gameModeDnd)
        assertEquals(false, parsed.gameModeKeepAwake)

        assertEquals(1, parsed.games.size)
        val restoredGame = parsed.games.first()
        assertEquals("com.example.racer", restoredGame.packageName)
        assertEquals("Racing,120Hz", restoredGame.tagsCsv)
        assertEquals(GameProfilePreset.CUSTOM.name, restoredGame.profilePreset)
        assertEquals(HudVisualStyle.CYBERPUNK_NEON.name, restoredGame.customHudStyle)
        assertTrue(restoredGame.hudStartMinimized)
        assertEquals(true, restoredGame.clearRamOnLaunch)
        assertEquals(false, restoredGame.dndOnLaunch)
        assertEquals(true, restoredGame.keepScreenAwake)

        assertEquals(1, parsed.sessions.size)
        assertEquals(91, parsed.sessions.first().overallScore)
        assertEquals(900_000L, parsed.sessions.first().durationMillis)
        assertEquals("Played on 5GHz Wi-Fi with fan cooler", parsed.sessions.first().notes)
        assertEquals("COOLER_ON,WIFI_5GHZ", parsed.sessions.first().matchTagsCsv)

        assertEquals(2, parsed.reflexScores.size)
        assertEquals(194L, parsed.reflexScores[0].scoreValueMs)
        assertEquals("APEX", parsed.reflexScores[0].rankBadge)
        assertEquals("GRIDSHOT_PRECISION", parsed.reflexScores[1].drillType)
        assertEquals(395L, parsed.reflexScores[1].scoreValueMs)
        assertEquals(94.5f, parsed.reflexScores[1].accuracyPercent, 0.05f)

        assertNull(ExportReportHelper.parseFullBackupJson("{\"unrelated\": true}", HudSettings()))
        assertNull(ExportReportHelper.parseFullBackupJson("not valid json", HudSettings()))
    }

    @Test
    fun `insights analytics computes game rankings, score delta, and filtered aggregate summary`() {
        val games = listOf(
            GameItem(packageName = "com.test.alpha", title = "Alpha Strike", customName = "Alpha Pro"),
            GameItem(packageName = "com.test.beta", title = "Beta Drift")
        )
        val sessions = listOf(
            GameSession(1, "com.test.alpha", "Alpha Strike", 1000L, 600_000L, 30, 5, 42, 37.0f, 76, 80, 75, 78, ""),
            GameSession(2, "com.test.alpha", "Alpha Strike", 2000L, 600_000L, 28, 4, 44, 38.0f, 78, 82, 76, 78, ""),
            GameSession(3, "com.test.alpha", "Alpha Strike", 3000L, 600_000L, 20, 2, 48, 36.5f, 90, 92, 88, 90, ""),
            GameSession(4, "com.test.alpha", "Alpha Strike", 4000L, 600_000L, 18, 2, 50, 36.0f, 92, 95, 90, 92, ""),
            GameSession(5, "com.test.beta", "Beta Drift", 5000L, 300_000L, 45, 9, 32, 42.5f, 70, 68, 70, 72, "")
        )

        val rankings = InsightsAnalytics.computeGameRankings(games, sessions)
        assertEquals(2, rankings.size)
        val top = rankings[0]
        assertEquals("com.test.alpha", top.packageName)
        assertEquals("Alpha Pro", top.displayName)
        assertEquals(4, top.sessionCount)
        assertEquals(84, top.avgOverallScore)
        assertEquals(24, top.avgLatencyMs)
        assertEquals(38.0f, top.peakTempC, 0.01f)
        assertEquals(14, top.scoreDelta)

        val second = rankings[1]
        assertEquals("com.test.beta", second.packageName)
        assertNull(second.scoreDelta)

        val filtered = InsightsAnalytics.filterSessions(sessions, "com.test.alpha")
        assertEquals(4, filtered.size)
        val summary = InsightsAnalytics.computeAggregateSummary(filtered)
        assertEquals(4, summary.sessionCount)
        assertEquals(84, summary.avgOverallScore)
        assertEquals(24, summary.avgLatencyMs)
        assertEquals(38.0f, summary.peakTempC, 0.01f)
    }

    @Test
    fun `pre-match readiness evaluates ready, caution, and warning states against HUD thresholds`() {
        val settings = HudSettings(
            warnLowRamThreshold = 15,
            warnHighTempThreshold = 40.0f,
            warnHighPingThreshold = 90
        )

        val optimal = PreMatchReadiness.evaluate(
            stats = LiveDeviceStats(
                freeRamPercent = 48,
                batteryTempC = 32.0f,
                networkLatencyMs = 24,
                batteryLevel = 78
            ),
            hudSettings = settings
        )
        assertEquals(ReadinessGrade.READY, optimal.grade)
        assertTrue(optimal.score >= 90)
        assertFalse(optimal.needsRamBoost)
        assertFalse(optimal.needsCooling)
        assertFalse(optimal.needsBetterNetwork)

        val stressed = PreMatchReadiness.evaluate(
            stats = LiveDeviceStats(
                freeRamPercent = 10,
                batteryTempC = 43.5f,
                networkLatencyMs = 135,
                batteryLevel = 14,
                isCharging = false
            ),
            hudSettings = settings
        )
        assertEquals(ReadinessGrade.NOT_READY, stressed.grade)
        assertTrue(stressed.score < 60)
        assertTrue(stressed.needsRamBoost)
        assertTrue(stressed.needsCooling)
        assertTrue(stressed.needsBetterNetwork)
        assertTrue(stressed.isBatteryLow)
    }

    @Test
    fun `network ping diagnostics parses custom host endpoints safely`() {
        assertEquals("1.1.1.1" to 443, NetworkPingDiagnostics.parseCustomEndpoint("1.1.1.1"))
        assertEquals("game.example.com" to 8443, NetworkPingDiagnostics.parseCustomEndpoint("https://game.example.com:8443/status"))
        assertEquals("8.8.8.8" to 53, NetworkPingDiagnostics.parseCustomEndpoint("  8.8.8.8:53  "))
        assertNull(NetworkPingDiagnostics.parseCustomEndpoint(""))
        assertNull(NetworkPingDiagnostics.parseCustomEndpoint("bad host name"))
        assertNull(NetworkPingDiagnostics.parseCustomEndpoint("1.1.1.1:99999"))
        assertNull(NetworkPingDiagnostics.parseCustomEndpoint("..invalid.."))
    }

    @Test
    fun `session comparison prioritizes same-game baselines and computes accurate deltas`() {
        val current = GameSession(10, "com.test.alpha", "Alpha", 5000L, 600_000L, 22, 2, 46, 36.2f, 92, 95, 90, 91, "")
        val olderAlpha = GameSession(8, "com.test.alpha", "Alpha", 3000L, 600_000L, 38, 7, 34, 39.4f, 78, 76, 78, 80, "")
        val newerBeta = GameSession(9, "com.test.beta", "Beta", 4500L, 300_000L, 30, 4, 40, 38.0f, 84, 85, 82, 85, "")

        val candidates = SessionComparison.candidateSessions(current, listOf(current, olderAlpha, newerBeta))
        assertEquals(2, candidates.size)
        assertEquals(8L, candidates[0].id)
        assertEquals(9L, candidates[1].id)

        val delta = SessionComparison.compare(current, olderAlpha)
        assertEquals(14, delta.overallScoreDelta)
        assertEquals(-16, delta.pingDeltaMs)
        assertEquals(-5, delta.jitterDeltaMs)
        assertEquals(-3.2f, delta.tempDeltaC ?: 0f, 0.05f)
        assertEquals(12, delta.ramDeltaPercent)
    }

    @Test
    fun `daily warmup tracks 3-drill completion, streaks, missed days, and readiness grade`() {
        val day10 = 10L
        var state = DailyWarmupEvaluator.normalizeForDay(DailyWarmupState(), day10)
        assertEquals(0, state.completedCount)
        assertEquals(ReflexDrillType.REACTION_SPEED, state.nextDrill)

        state = DailyWarmupEvaluator.recordDrillCompletion(state, ReflexDrillType.REACTION_SPEED, 195L, day10)
        assertEquals(1, state.completedCount)
        assertEquals(0, state.currentStreakDays)
        assertEquals(ReflexDrillType.TARGET_BLITZ, state.nextDrill)

        state = DailyWarmupEvaluator.recordDrillCompletion(state, ReflexDrillType.TARGET_BLITZ, 4200L, day10)
        assertEquals(2, state.completedCount)
        assertEquals(ReflexDrillType.GRIDSHOT_PRECISION, state.nextDrill)

        state = DailyWarmupEvaluator.recordDrillCompletion(state, ReflexDrillType.GRIDSHOT_PRECISION, 480L, day10)
        assertTrue(state.isTodayComplete)
        assertEquals(WarmupGrade.S, state.warmupGrade)
        assertEquals(1, state.currentStreakDays)
        assertEquals(1, state.bestStreakDays)
        assertNull(state.nextDrill)

        // Repeat drill on same day should keep streak at 1 and keep best score
        state = DailyWarmupEvaluator.recordDrillCompletion(state, ReflexDrillType.REACTION_SPEED, 250L, day10)
        assertEquals(1, state.currentStreakDays)
        assertEquals(195L, state.reactionBestTodayMs)

        // Next day preserves streak until all 3 complete, then increments to 2
        var day11 = DailyWarmupEvaluator.normalizeForDay(state, day10 + 1)
        assertEquals(0, day11.completedCount)
        assertEquals(1, day11.currentStreakDays)
        day11 = DailyWarmupEvaluator.recordDrillCompletion(day11, ReflexDrillType.REACTION_SPEED, 240L, day10 + 1)
        day11 = DailyWarmupEvaluator.recordDrillCompletion(day11, ReflexDrillType.TARGET_BLITZ, 6000L, day10 + 1)
        day11 = DailyWarmupEvaluator.recordDrillCompletion(day11, ReflexDrillType.GRIDSHOT_PRECISION, 650L, day10 + 1)
        assertEquals(2, day11.currentStreakDays)
        assertEquals(2, day11.bestStreakDays)
        assertEquals(WarmupGrade.A, day11.warmupGrade)

        // Missing a full day resets current streak but keeps best streak
        val day13 = DailyWarmupEvaluator.normalizeForDay(day11, day10 + 3)
        assertEquals(0, day13.currentStreakDays)
        assertEquals(2, day13.bestStreakDays)
    }

    @Test
    fun `thermal battery analyzer detects cooling rate, cooldown ETA, and battery runtime`() {
        val base = 1_000_000L
        val coolingSamples = listOf(
            ThermalSample(base, 41.0f, 60, isCharging = false),
            ThermalSample(base + 60_000L, 40.0f, 59, isCharging = false),
            ThermalSample(base + 120_000L, 39.0f, 59, isCharging = false),
            ThermalSample(base + 180_000L, 38.0f, 58, isCharging = false)
        )
        val summary = ThermalBatteryAnalyzer.analyze(
            samples = coolingSamples,
            currentTempC = 38.0f,
            currentBatteryLevel = 58,
            isCharging = false
        )
        assertEquals(ThermalTrend.COOLING, summary.trend)
        assertEquals(-1.0f, summary.tempRatePerMin ?: 0f, 0.05f)
        assertEquals(3, summary.cooldownMinutesToTarget)
        assertNotNull(summary.drainRatePercentPerHour)
        assertEquals(40.0f, summary.drainRatePercentPerHour ?: 0f, 0.5f)
        assertNotNull(summary.estimatedMinutesRemaining)

        val chargingSummary = ThermalBatteryAnalyzer.analyze(
            samples = coolingSamples,
            currentTempC = 38.0f,
            currentBatteryLevel = 58,
            isCharging = true
        )
        assertNull(chargingSummary.estimatedMinutesRemaining)
        assertNull(chargingSummary.drainRatePercentPerHour)
    }

    @Test
    fun `scorecard png generator renders valid shareable image file`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val session = GameSession(
            id = 99L,
            packageName = "com.example.arena",
            gameTitle = "Arena Legends",
            startTime = 1715000000000L,
            durationMillis = 1_200_000L,
            avgLatencyMs = 26,
            pingJitterMs = 3,
            minFreeRamPercent = 44,
            peakBatteryTempC = 36.5f,
            overallScore = 90,
            pingScore = 93,
            memoryScore = 84,
            tempScore = 92,
            summaryText = "Smooth frame pacing across the match.",
            notes = "5GHz Wi-Fi • Cooler On"
        )
        val png = ScorecardImageGenerator.createScorecardPngFile(context, session)
        assertNotNull(png)
        requireNotNull(png)
        assertTrue(png.exists())
        assertTrue(png.length() > 10_000L)
        assertTrue(png.name.endsWith(".png"))
        png.delete()
    }

    @Test
    fun `game library filter supports search, favorites merge, and all sort modes`() {
        val alpha = GameItem(
            packageName = "com.test.alpha",
            title = "Alpha Arena",
            customName = "Squad Arena",
            totalPlaytimeMillis = 1_800_000L,
            sessionCount = 2,
            lastPlayedTimestamp = 2000L,
            tagsCsv = "FPS,Ranked"
        )
        val beta = GameItem(
            packageName = "com.test.beta",
            title = "Beta Drift",
            totalPlaytimeMillis = 5_400_000L,
            sessionCount = 4,
            lastPlayedTimestamp = 3000L,
            tagsCsv = "Racing"
        )
        val gamma = GameItem(
            packageName = "com.test.gamma",
            title = "Gamma Quest",
            totalPlaytimeMillis = 0L,
            sessionCount = 0,
            lastPlayedTimestamp = 0L,
            tagsCsv = "RPG"
        )
        val games = listOf(alpha, beta, gamma)
        val sessions = listOf(
            GameSession(1, "com.test.alpha", "Alpha", 2000L, 600_000L, 22, 2, 46, 36f, 94, 95, 92, 95, ""),
            GameSession(2, "com.test.beta", "Beta", 3000L, 600_000L, 38, 6, 34, 39f, 79, 80, 78, 80, "")
        )
        val starred = setOf("com.test.gamma")

        // Search matches customName, title, and tags case-insensitively
        assertEquals(listOf("com.test.alpha"), GameLibraryFilter.filterAndSort(games, "ALL", "squad", GameSortMode.RECENT, starred, sessions).map { it.packageName })
        assertEquals(listOf("com.test.alpha"), GameLibraryFilter.filterAndSort(games, "ALL", "ranked", GameSortMode.RECENT, starred, sessions).map { it.packageName })
        assertEquals(listOf("com.test.beta"), GameLibraryFilter.filterAndSort(games, "ALL", "drift", GameSortMode.RECENT, starred, sessions).map { it.packageName })

        // Favorites filter merges starred games and games with recorded sessions
        val favs = GameLibraryFilter.filterAndSort(games, "FAVORITES", "", GameSortMode.RECENT, starred, sessions).map { it.packageName }
        assertEquals(listOf("com.test.gamma", "com.test.beta", "com.test.alpha"), favs)

        // Sort modes
        assertEquals(listOf("com.test.beta", "com.test.alpha", "com.test.gamma"), GameLibraryFilter.filterAndSort(games, "ALL", "", GameSortMode.MOST_PLAYED, starred, sessions).map { it.packageName })
        assertEquals(listOf("com.test.beta", "com.test.gamma", "com.test.alpha"), GameLibraryFilter.filterAndSort(games, "ALL", "", GameSortMode.NAME_AZ, starred, sessions).map { it.packageName })
        assertEquals(listOf("com.test.alpha", "com.test.beta", "com.test.gamma"), GameLibraryFilter.filterAndSort(games, "ALL", "", GameSortMode.BEST_SCORE, starred, sessions).map { it.packageName })
    }

    @Test
    fun `full backup round-trips crosshair settings and starred favorite packages`() {
        val hud = HudSettings(
            isCrosshairEnabled = true,
            crosshairStyle = CrosshairStyle.CIRCLE_DOT,
            crosshairColorHex = CrosshairColorPreset.CYAN.colorHex,
            crosshairSizeDp = 34f,
            crosshairOpacity = 0.7f,
            crosshairThicknessDp = 3.0f
        )
        val favorites = setOf("com.test.alpha", "com.test.gamma")
        val json = ExportReportHelper.buildFullBackupJson(
            sessions = emptyList(),
            games = emptyList(),
            reflexScores = emptyList(),
            hudSettings = hud,
            gameModeState = GameModeState(),
            favoritePackages = favorites
        )
        val parsed = ExportReportHelper.parseFullBackupJson(json, HudSettings())
        assertNotNull(parsed)
        requireNotNull(parsed)
        assertEquals(ExportReportHelper.BACKUP_SCHEMA_VERSION, parsed.schemaVersion)
        assertEquals(favorites, parsed.favoritePackages)
        val restoredHud = parsed.hudSettings
        assertNotNull(restoredHud)
        requireNotNull(restoredHud)
        assertTrue(restoredHud.isCrosshairEnabled)
        assertEquals(CrosshairStyle.CIRCLE_DOT, restoredHud.crosshairStyle)
        assertEquals(CrosshairColorPreset.CYAN.colorHex, restoredHud.crosshairColorHex)
        assertEquals(34f, restoredHud.crosshairSizeDp, 0.01f)
        assertEquals(0.7f, restoredHud.crosshairOpacity, 0.01f)
        assertEquals(3.0f, restoredHud.crosshairThicknessDp, 0.01f)
    }

    @Test
    fun `new release 1_4_0 format strings format cleanly across all 29 locales`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val locales = listOf(
            "ar", "cs", "da", "de", "el", "es", "fi", "fr", "hi", "hu",
            "in", "it", "iw", "ja", "ko", "ms", "nb", "nl", "pl", "pt",
            "ro", "ru", "sv", "th", "tr", "uk", "vi", "zh-CN", "zh-TW"
        )
        for (tag in locales) {
            val config = Configuration(baseContext.resources.configuration)
            config.setLocale(Locale.forLanguageTag(tag))
            val res = baseContext.createConfigurationContext(config).resources
            val dpText = res.getString(R.string.crosshair_dp_fmt, 26)
            assertTrue("$tag dpText=$dpText", dpText.isNotBlank() && dpText.contains("dp"))
            assertTrue(res.getString(R.string.crosshair_thickness_fmt, "2.5").contains("2.5"))
            assertTrue(res.getString(R.string.no_games_search_fmt, "Arena").contains("Arena"))
        }
    }

    @Test
    fun `per-game crosshair overrides resolve and serialize cleanly`() {
        val global = HudSettings(
            isCrosshairEnabled = false,
            crosshairStyle = CrosshairStyle.CROSS,
            crosshairColorHex = CrosshairColorPreset.NEON_GREEN.colorHex
        )
        val override = GameCrosshairOverride(
            enabled = true,
            style = CrosshairStyle.CHEVRON,
            colorHex = CrosshairColorPreset.RED.colorHex
        )
        val resolved = GameCrosshairOverrides.resolve(global, override)
        assertTrue(resolved.isCrosshairEnabled)
        assertEquals(CrosshairStyle.CHEVRON, resolved.crosshairStyle)
        assertEquals(CrosshairColorPreset.RED.colorHex, resolved.crosshairColorHex)

        // Null override preserves global settings
        val fallback = GameCrosshairOverrides.resolve(global, null)
        assertFalse(fallback.isCrosshairEnabled)
        assertEquals(CrosshairStyle.CROSS, fallback.crosshairStyle)

        val map = mapOf("com.test.fps" to override)
        val json = ExportReportHelper.buildFullBackupJson(
            sessions = emptyList(),
            games = emptyList(),
            reflexScores = emptyList(),
            hudSettings = global.copy(breakReminderMinutes = 45),
            gameModeState = GameModeState(),
            gameCrosshairOverrides = map
        )
        val parsed = ExportReportHelper.parseFullBackupJson(json, HudSettings())
        assertNotNull(parsed)
        requireNotNull(parsed)
        assertEquals(4, parsed.schemaVersion)
        assertEquals(45, parsed.hudSettings?.breakReminderMinutes)
        assertEquals(override, parsed.gameCrosshairOverrides["com.test.fps"])
    }

    @Test
    fun `break reminder timer handles off, threshold, snooze, and next cycle`() {
        assertFalse(BreakReminderHelper.shouldShowReminder(elapsedSeconds = 3600L, intervalMinutes = 0, snoozedUntilSeconds = 0L))
        assertFalse(BreakReminderHelper.shouldShowReminder(elapsedSeconds = 1799L, intervalMinutes = 30, snoozedUntilSeconds = 0L))
        assertTrue(BreakReminderHelper.shouldShowReminder(elapsedSeconds = 1800L, intervalMinutes = 30, snoozedUntilSeconds = 0L))

        val snoozed = BreakReminderHelper.nextSnoozeSeconds(elapsedSeconds = 1800L, snoozeMinutes = 10)
        assertEquals(2400L, snoozed)
        assertFalse(BreakReminderHelper.shouldShowReminder(elapsedSeconds = 2399L, intervalMinutes = 30, snoozedUntilSeconds = snoozed))
        assertTrue(BreakReminderHelper.shouldShowReminder(elapsedSeconds = 2400L, intervalMinutes = 30, snoozedUntilSeconds = snoozed))

        val nextCycle = BreakReminderHelper.nextCycleSeconds(elapsedSeconds = 1850L, intervalMinutes = 30)
        assertEquals(3600L, nextCycle)
        assertFalse(BreakReminderHelper.shouldShowReminder(elapsedSeconds = 3599L, intervalMinutes = 30, snoozedUntilSeconds = nextCycle))
        assertTrue(BreakReminderHelper.shouldShowReminder(elapsedSeconds = 3600L, intervalMinutes = 30, snoozedUntilSeconds = nextCycle))
    }

    @Test
    fun `release 1_5_0 format strings format cleanly across all 29 locales`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val locales = listOf(
            "ar", "cs", "da", "de", "el", "es", "fi", "fr", "hi", "hu",
            "in", "it", "iw", "ja", "ko", "ms", "nb", "nl", "pl", "pt",
            "ro", "ru", "sv", "th", "tr", "uk", "vi", "zh-CN", "zh-TW"
        )
        for (tag in locales) {
            val config = Configuration(baseContext.resources.configuration)
            config.setLocale(Locale.forLanguageTag(tag))
            val res = baseContext.createConfigurationContext(config).resources
            assertTrue("$tag streak", res.getString(R.string.widget_streak_value_fmt, 5).isNotBlank())
            assertTrue("$tag break mins", res.getString(R.string.break_reminder_mins_fmt, 45).isNotBlank())
            assertTrue("$tag break banner", res.getString(R.string.hud_break_banner_fmt, 45).isNotBlank())
        }
    }

    @Test
    fun `gaming goals evaluator filters 7-day window and unlocks milestone badges`() {
        val now = 20L * 24L * 60L * 60L * 1000L
        val oneDay = 24L * 60L * 60L * 1000L
        val sessions = listOf(
            // Old session outside 7-day window (should count for all-time badges, not weekly minutes)
            GameSession(1L, "com.test.old", "Old Game", now - 10 * oneDay, 3_600_000L, 45, 5, 30, 39.0f, 80, 80, 80, 80, ""),
            // Recent sessions inside 7-day window
            GameSession(2L, "com.test.val", "Valorant Mobile", now - 2 * oneDay, 3_600_000L, 28, 2, 42, 35.5f, 92, 95, 90, 91, ""),
            GameSession(3L, "com.test.val", "Valorant Mobile", now - 1 * oneDay, 4_200_000L, 38, 4, 40, 37.5f, 84, 82, 85, 85, "")
        )

        val summary = GamingGoalsEvaluator.evaluate(
            allSessions = sessions,
            weeklyGoalMinutes = 120,
            bestWarmupStreakDays = 3,
            nowMillis = now
        )

        assertEquals(130, summary.weeklyPlaytimeMinutes)
        assertEquals(2, summary.weeklySessionCount)
        assertEquals(88, summary.weeklyAvgScore)
        assertEquals(92, summary.weeklyBestScore)
        assertEquals("Valorant Mobile", summary.topGameTitle)
        assertTrue(summary.isGoalMet)
        assertEquals(1f, summary.progressFraction, 0.001f)

        val unlocked = summary.badges.filter { it.unlocked }.map { it.id }.toSet()
        assertTrue(MilestoneBadgeId.FIRST_DROP in unlocked)
        assertTrue(MilestoneBadgeId.LOW_PING_SNIPER in unlocked)
        assertTrue(MilestoneBadgeId.COOL_UNDER_FIRE in unlocked)
        assertTrue(MilestoneBadgeId.S_TIER_SCORE in unlocked)
        assertTrue(MilestoneBadgeId.WARMUP_STREAK_3 in unlocked)
        assertTrue(MilestoneBadgeId.WEEKLY_GOAL_MET in unlocked)
        assertFalse(MilestoneBadgeId.GRIND_MODE in unlocked)
        assertFalse(MilestoneBadgeId.VETERAN in unlocked)
    }

    @Test
    fun `sensitivity converter matches yaw ratios and preserves cm per 360 across games`() {
        val valToCs = SensitivityConverter.convert(
            sourceGame = FpsGameSensitivity.VALORANT,
            targetGame = FpsGameSensitivity.CS2,
            sourceSensitivity = 0.4,
            sourceDpi = 800,
            targetDpi = 800
        )
        assertNotNull(valToCs)
        requireNotNull(valToCs)
        // 0.4 * 0.07 / 0.022 = 1.2727...
        assertEquals(1.273, valToCs.convertedSensitivity, 0.002)
        assertEquals(valToCs.convertedSensitivity * 800.0, valToCs.eDpi, 0.5)
        assertEquals(40.82, valToCs.cmPer360, 0.05)

        val roundTrip = SensitivityConverter.convert(
            sourceGame = FpsGameSensitivity.CS2,
            targetGame = FpsGameSensitivity.VALORANT,
            sourceSensitivity = valToCs.convertedSensitivity,
            sourceDpi = 800,
            targetDpi = 1600
        )
        assertNotNull(roundTrip)
        requireNotNull(roundTrip)
        assertEquals(0.2, roundTrip.convertedSensitivity, 0.002)
        assertEquals(valToCs.cmPer360, roundTrip.cmPer360, 0.1)

        assertNull(SensitivityConverter.convert(FpsGameSensitivity.VALORANT, FpsGameSensitivity.CS2, 0.0, 800))
        assertNull(SensitivityConverter.convert(FpsGameSensitivity.VALORANT, FpsGameSensitivity.CS2, 0.5, 0))
        assertNull(SensitivityConverter.convert(FpsGameSensitivity.VALORANT, FpsGameSensitivity.CS2, 0.5, 800, -100))
    }

    @Test
    fun `release 1_6_0 format strings format cleanly across all 29 locales`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val locales = listOf(
            "ar", "cs", "da", "de", "el", "es", "fi", "fr", "hi", "hu",
            "in", "it", "iw", "ja", "ko", "ms", "nb", "nl", "pl", "pt",
            "ro", "ru", "sv", "th", "tr", "uk", "vi", "zh-CN", "zh-TW"
        )
        for (tag in locales) {
            val config = Configuration(baseContext.resources.configuration)
            config.setLocale(Locale.forLanguageTag(tag))
            val res = baseContext.createConfigurationContext(config).resources
            assertTrue("$tag shortcut", res.getString(R.string.shortcut_launch_fmt, "Arena").contains("Arena"))
            assertTrue("$tag progress", res.getString(R.string.goals_progress_fmt, "2h", "5h").isNotBlank())
            assertTrue("$tag hours chip", res.getString(R.string.goals_hours_chip_fmt, 5).isNotBlank())
            assertTrue("$tag badges unlocked", res.getString(R.string.goals_badges_unlocked_fmt, 3, 8).isNotBlank())
        }
    }

    @Test
    fun `weekly recap png generator renders valid shareable image file`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val summary = WeeklyGoalsSummary(
            weeklyGoalMinutes = 300,
            weeklyPlaytimeMinutes = 340,
            weeklySessionCount = 9,
            weeklyAvgScore = 89,
            weeklyBestScore = 96,
            topGameTitle = "Valorant Mobile",
            progressFraction = 1f,
            isGoalMet = true,
            badges = MilestoneBadgeId.entries.mapIndexed { idx, id ->
                MilestoneBadgeState(id = id, unlocked = idx < 5)
            }
        )
        val png = WeeklyRecapImageGenerator.createWeeklyRecapPngFile(context, summary)
        assertNotNull(png)
        requireNotNull(png)
        assertTrue(png.exists())
        assertTrue(png.length() > 10_000L)
        assertTrue(png.name.endsWith(".png"))
        png.delete()
    }

    @Test
    fun `tracking target engine computes bounded coordinates and hit detection`() {
        for (elapsed in 0L..20_000L step 500L) {
            val (x, y) = TrackingTargetEngine.computeTargetPosition(elapsedMs = elapsed, phaseOffsetRad = 0.75)
            assertTrue("x out of bounds at $elapsed: $x", x in 0.14f..0.86f)
            assertTrue("y out of bounds at $elapsed: $y", y in 0.16f..0.84f)
        }

        assertTrue(TrackingTargetEngine.isPointOnTarget(0.50f, 0.50f, 0.50f, 0.50f))
        assertTrue(TrackingTargetEngine.isPointOnTarget(0.58f, 0.50f, 0.50f, 0.50f))
        assertFalse(TrackingTargetEngine.isPointOnTarget(0.80f, 0.50f, 0.50f, 0.50f))
    }

    @Test
    fun `reflex audio feedback safely handles cues and release`() {
        val feedback = ReflexAudioFeedback()
        feedback.playGoCue(enabled = false)
        feedback.playHitCue(enabled = false)
        feedback.playMissCue(enabled = false)
        feedback.playCompleteCue(enabled = false)

        feedback.playGoCue(enabled = true)
        feedback.playHitCue(enabled = true)
        feedback.playMissCue(enabled = true)
        feedback.playCompleteCue(enabled = true)
        feedback.release()
    }

    @Test
    fun `release 1_7_0 format strings format cleanly across all 29 locales`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val locales = listOf(
            "ar", "cs", "da", "de", "el", "es", "fi", "fr", "hi", "hu",
            "in", "it", "iw", "ja", "ko", "ms", "nb", "nl", "pl", "pt",
            "ro", "ru", "sv", "th", "tr", "uk", "vi", "zh-CN", "zh-TW"
        )
        for (tag in locales) {
            val config = Configuration(baseContext.resources.configuration)
            config.setLocale(Locale.forLanguageTag(tag))
            val res = baseContext.createConfigurationContext(config).resources
            val acc = res.getString(R.string.tracking_accuracy_fmt, 87)
            assertTrue("$tag tracking_accuracy_fmt=$acc", acc.contains("%"))
            val streak = res.getString(R.string.tracking_streak_fmt, "4.2")
            assertTrue("$tag tracking_streak_fmt=$streak", streak.contains("4.2"))
            val pct = res.getString(R.string.tracking_result_pct_fmt, 92)
            assertTrue("$tag tracking_result_pct_fmt=$pct", pct.contains("%"))
            val best = res.getString(R.string.tracking_streak_best_fmt, "6.5")
            assertTrue("$tag tracking_streak_best_fmt=$best", best.contains("6.5"))
        }
    }

    @Test
    fun `frame pacing analyzer computes accurate fps, p95, jank percent, and stability grade`() {
        // Empty frame list returns safe fallback
        val emptySnapshot = FramePacingAnalyzer.computeSnapshot(emptyList(), targetRefreshHz = 60)
        assertEquals(0, emptySnapshot.fps)
        assertEquals(60, emptySnapshot.targetRefreshHz)
        assertEquals(FrameStabilityGrade.SMOOTH, emptySnapshot.grade)

        // Steady 60 FPS (16.6ms per frame)
        val steady60Frames = List(30) { 16.6f }
        val snapshot60 = FramePacingAnalyzer.computeSnapshot(steady60Frames, targetRefreshHz = 60)
        assertEquals(60, snapshot60.fps)
        assertEquals(16.6f, snapshot60.avgFrameTimeMs, 0.1f)
        assertEquals(16.6f, snapshot60.p95FrameTimeMs, 0.1f)
        assertEquals(0, snapshot60.jankPercent)
        assertEquals(FrameStabilityGrade.SMOOTH, snapshot60.grade)

        // Steady 120 FPS (8.33ms per frame)
        val steady120Frames = List(40) { 8.33f }
        val snapshot120 = FramePacingAnalyzer.computeSnapshot(steady120Frames, targetRefreshHz = 120)
        assertEquals(120, snapshot120.fps)
        assertEquals(8.3f, snapshot120.avgFrameTimeMs, 0.2f)
        assertEquals(0, snapshot120.jankPercent)
        assertEquals(FrameStabilityGrade.SMOOTH, snapshot120.grade)

        // Stuttering session with high frame times (> 22.5ms on 60Hz target)
        val stutterFrames = List(20) { 16.6f } + List(10) { 45.0f }
        val stutterSnapshot = FramePacingAnalyzer.computeSnapshot(stutterFrames, targetRefreshHz = 60)
        assertTrue(stutterSnapshot.jankPercent >= 20)
        assertEquals(FrameStabilityGrade.STUTTERING, stutterSnapshot.grade)
    }

    @Test
    fun `touch hardware analyzer computes accurate interval hz, tier classification, and edge deadzones`() {
        // Hz calculation from interval
        assertEquals(60, TouchHardwareAnalyzer.computeHzFromInterval(16.6f))
        assertEquals(120, TouchHardwareAnalyzer.computeHzFromInterval(8.33f))
        assertEquals(240, TouchHardwareAnalyzer.computeHzFromInterval(4.16f))

        // Interval list with trimmed mean (120Hz = 8ms samples)
        val samples120 = listOf(8L, 9L, 8L, 8L, 9L, 8L, 8L, 9L, 8L, 8L)
        val hz120 = TouchHardwareAnalyzer.computeIntervalHz(samples120)
        assertTrue("Expected ~120Hz but got $hz120", hz120 in 115..130)

        // Tier classification
        assertEquals(TouchTier.STANDARD_60HZ, TouchHardwareAnalyzer.classifyTier(60))
        assertEquals(TouchTier.STANDARD_60HZ, TouchHardwareAnalyzer.classifyTier(90))
        assertEquals(TouchTier.SMOOTH_120HZ, TouchHardwareAnalyzer.classifyTier(120))
        assertEquals(TouchTier.SMOOTH_120HZ, TouchHardwareAnalyzer.classifyTier(180))
        assertEquals(TouchTier.ESPORTS_240HZ_PLUS, TouchHardwareAnalyzer.classifyTier(240))
        assertEquals(TouchTier.ESPORTS_240HZ_PLUS, TouchHardwareAnalyzer.classifyTier(360))

        // Edge deadzone calculation
        val points = listOf(
            Offset(5f, 200f),    // touches left edge
            Offset(995f, 200f),  // touches right edge
            Offset(500f, 5f),    // touches top edge
            Offset(500f, 1995f)  // touches bottom edge
        )
        val (coverage, marginDp) = TouchHardwareAnalyzer.computeEdgeDeadzone(
            positions = points,
            widthPx = 1000f,
            heightPx = 2000f,
            density = 2.0f
        )
        assertEquals(100, coverage)
        assertEquals(2.5f, marginDp, 0.1f) // 5px / 2.0 density = 2.5dp
    }

    @Test
    fun `full local backup round-trip preserves showFpsMeter setting`() {
        val hud = HudSettings(showFpsMeter = false)
        val json = ExportReportHelper.buildFullBackupJson(
            sessions = emptyList(),
            games = emptyList(),
            reflexScores = emptyList(),
            hudSettings = hud,
            gameModeState = GameModeState()
        )
        val parsed = ExportReportHelper.parseFullBackupJson(json, HudSettings(showFpsMeter = true))
        assertNotNull(parsed)
        requireNotNull(parsed)
        assertEquals(false, parsed.hudSettings?.showFpsMeter)
    }

    @Test
    fun `release 1_8_0 format strings format cleanly across all 29 locales`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val locales = listOf(
            "ar", "cs", "da", "de", "el", "es", "fi", "fr", "hi", "hu",
            "in", "it", "iw", "ja", "ko", "ms", "nb", "nl", "pl", "pt",
            "ro", "ru", "sv", "th", "tr", "uk", "vi", "zh-CN", "zh-TW"
        )
        for (tag in locales) {
            val config = Configuration(baseContext.resources.configuration)
            config.setLocale(Locale.forLanguageTag(tag))
            val res = baseContext.createConfigurationContext(config).resources

            val fpsVal = res.getString(R.string.hud_fps_value_fmt, 60, "16.6")
            assertTrue("$tag hud_fps_value_fmt=$fpsVal", fpsVal.contains("16.6"))

            val pillFps = res.getString(R.string.hud_pill_fps_fmt, 120)
            assertTrue("$tag hud_pill_fps_fmt=$pillFps", pillFps.isNotBlank())

            val jankPct = res.getString(R.string.hud_frame_jank_pct_fmt, 12)
            assertTrue("$tag hud_frame_jank_pct_fmt=$jankPct", jankPct.contains("%"))

            val p95 = res.getString(R.string.hud_frame_p95_fmt, "18.2")
            assertTrue("$tag hud_frame_p95_fmt=$p95", p95.contains("18.2"))

            val sessionFps = res.getString(R.string.session_fps_jank_fmt, 59, 3)
            assertTrue("$tag session_fps_jank_fmt=$sessionFps", sessionFps.contains("%"))

            val reach = res.getString(R.string.touch_lab_edge_reach_fmt, 100, 48)
            assertTrue("$tag touch_lab_edge_reach_fmt=$reach", reach.contains("%"))

            val hz = res.getString(R.string.touch_lab_hz_fmt, 240)
            assertTrue("$tag touch_lab_hz_fmt=$hz", hz.isNotBlank())

            val ms = res.getString(R.string.touch_lab_ms_fmt, "4.2")
            assertTrue("$tag touch_lab_ms_fmt=$ms", ms.contains("4.2"))

            val dp = res.getString(R.string.touch_lab_dp_fmt, "2.5")
            assertTrue("$tag touch_lab_dp_fmt=$dp", dp.contains("2.5"))
        }
    }

    @Test
    fun `tip_jar_subtitle has no literal double percent across all 30 locales`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val defaultSubtitle = baseContext.getString(R.string.tip_jar_subtitle)
        assertFalse("Default tip_jar_subtitle contains %%: $defaultSubtitle", defaultSubtitle.contains("%%"))
        assertTrue("Default tip_jar_subtitle missing %: $defaultSubtitle", defaultSubtitle.contains("%"))

        val locales = listOf(
            "ar", "cs", "da", "de", "el", "es", "fi", "fr", "hi", "hu",
            "in", "it", "iw", "ja", "ko", "ms", "nb", "nl", "pl", "pt",
            "ro", "ru", "sv", "th", "tr", "uk", "vi", "zh-CN", "zh-TW"
        )
        for (tag in locales) {
            val config = Configuration(baseContext.resources.configuration)
            config.setLocale(Locale.forLanguageTag(tag))
            val locSubtitle = baseContext.createConfigurationContext(config).getString(R.string.tip_jar_subtitle)
            assertFalse("$tag tip_jar_subtitle contains %%: $locSubtitle", locSubtitle.contains("%%"))
            assertTrue("$tag tip_jar_subtitle missing %: $locSubtitle", locSubtitle.contains("%"))
        }
    }
}

