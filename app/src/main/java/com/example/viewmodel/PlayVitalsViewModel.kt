package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.db.GameDatabase
import com.example.data.model.CrosshairColorPreset
import com.example.data.model.CrosshairStyle
import com.example.data.model.GameItem
import com.example.data.model.GameProfilePreset
import com.example.data.model.GameSession
import com.example.data.model.HudSettings
import com.example.data.model.HudVisualStyle
import com.example.data.model.ReflexScore
import com.example.data.model.ThemeMode
import com.example.data.repository.GameRepository
import com.example.service.HudOverlayService
import android.provider.Settings
import com.example.system.AiAdviceResult
import com.example.system.AiEngineConfig
import com.example.system.AiEngineMode
import com.example.system.ByokKeyTestResult
import com.example.system.ByokModelTier
import com.example.system.DailyWarmupEvaluator
import com.example.system.DailyWarmupState
import com.example.system.DeviceMonitor
import com.example.system.DynamicShortcutsHelper
import com.example.system.ExportReportHelper
import com.example.system.GameCrosshairOverride
import com.example.system.GameCrosshairOverrides
import com.example.system.GameModeManager
import com.example.system.GamingGoalsEvaluator
import com.example.system.GeminiHardwareAdvisor
import com.example.system.LiveDeviceStats
import com.example.system.OptimizationResult
import com.example.system.ParsedBackupBundle
import com.example.system.PlayVitalsHelper
import com.example.system.PlayVitalsWidgetProvider
import com.example.system.ReflexAudioFeedback
import com.example.system.TrackingDrillState
import com.example.system.TrackingTargetEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

enum class ActiveScreen {
    ONBOARDING,
    DASHBOARD,
    GAME_DETAIL,
    SESSION_REPORT,
    GAME_INSIGHTS,
    GFX_GUIDE,
    GAME_MODE,
    HUD_SETTINGS,
    REFLEX_TRAINER,
    MANAGE_GAMES
}

enum class ReflexDrillType {
    REACTION_SPEED,
    TARGET_BLITZ,
    GRIDSHOT_PRECISION,
    TARGET_TRACKING
}

enum class ReactionState {
    IDLE,
    WAITING_FOR_GREEN,
    READY_TAP_NOW,
    EARLY_TAP,
    RESULT
}

data class TargetPosition(
    val id: Int,
    val xPercent: Float,
    val yPercent: Float,
    val isHit: Boolean = false
)

data class GridshotState(
    val isActive: Boolean = false,
    val activeCells: Set<Int> = emptySet(),
    val hits: Int = 0,
    val misses: Int = 0,
    val timeRemainingMs: Long = 30_000L,
    val lastResultMsPerHit: Long? = null,
    val lastAccuracyPercent: Float? = null,
    val lastTotalHits: Int? = null,
    val lastMissCell: Int? = null,
    val lastHitCell: Int? = null
) {
    val accuracyPercent: Int
        get() {
            val total = hits + misses
            return if (total <= 0) 100 else ((hits * 100f) / total).roundToInt().coerceIn(0, 100)
        }
}

data class GfxRecommendation(
    val graphicsLevel: String = "",
    val frameRate: String = "",
    val resolutionScale: String = "",
    val shadows: String = "",
    val hardwareTier: String = "",
    val isAnalyzing: Boolean = true
)

data class GameModeState(
    val isGameModeEnabled: Boolean = false,
    val clearMemoryEnabled: Boolean = true,
    val doNotDisturbEnabled: Boolean = false,
    val keepScreenAwakeEnabled: Boolean = true,
    val hasDndPermission: Boolean = false,
    val lastOptimizationResult: OptimizationResult? = null
)

class PlayVitalsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: GameRepository
    private val deviceMonitor: DeviceMonitor
    private val launcherHelper: PlayVitalsHelper
    private val gameModeManager: GameModeManager
    private val geminiHardwareAdvisor = GeminiHardwareAdvisor(application)

    // Background scan state
    private val _isScanningPackageManager = MutableStateFlow(false)
    val isScanningPackageManager: StateFlow<Boolean> = _isScanningPackageManager.asStateFlow()

    private val _scannedGameCount = MutableStateFlow(0)
    val scannedGameCount: StateFlow<Int> = _scannedGameCount.asStateFlow()

    // Local Backup & Restore State
    private val _exportStatusMessage = MutableStateFlow<String?>(null)
    val exportStatusMessage: StateFlow<String?> = _exportStatusMessage.asStateFlow()

    private val _pendingRestoreBundle = MutableStateFlow<ParsedBackupBundle?>(null)
    val pendingRestoreBundle: StateFlow<ParsedBackupBundle?> = _pendingRestoreBundle.asStateFlow()

    private val _isBackupBusy = MutableStateFlow(false)
    val isBackupBusy: StateFlow<Boolean> = _isBackupBusy.asStateFlow()

    // Hybrid AI Engine & BYOK Advisor State
    private val _aiEngineConfig = MutableStateFlow(AiEngineConfig())
    val aiEngineConfig: StateFlow<AiEngineConfig> = _aiEngineConfig.asStateFlow()

    private val _geminiAdviceResult = MutableStateFlow<AiAdviceResult?>(null)
    val geminiAdviceResult: StateFlow<AiAdviceResult?> = _geminiAdviceResult.asStateFlow()

    private val _selectedGfxGame = MutableStateFlow<GameItem?>(null)
    val selectedGfxGame: StateFlow<GameItem?> = _selectedGfxGame.asStateFlow()

    private val _isGeneratingGeminiAdvice = MutableStateFlow(false)
    val isGeneratingGeminiAdvice: StateFlow<Boolean> = _isGeneratingGeminiAdvice.asStateFlow()

    private val _sessionAiAdviceResult = MutableStateFlow<AiAdviceResult?>(null)
    val sessionAiAdviceResult: StateFlow<AiAdviceResult?> = _sessionAiAdviceResult.asStateFlow()
    private var lastAnalyzedSessionId: Long = -1L

    private val _isGeneratingSessionAdvice = MutableStateFlow(false)
    val isGeneratingSessionAdvice: StateFlow<Boolean> = _isGeneratingSessionAdvice.asStateFlow()

    private val _byokTestResult = MutableStateFlow<ByokKeyTestResult?>(null)
    val byokTestResult: StateFlow<ByokKeyTestResult?> = _byokTestResult.asStateFlow()

    private val _isTestingByokKey = MutableStateFlow(false)
    val isTestingByokKey: StateFlow<Boolean> = _isTestingByokKey.asStateFlow()

    // Navigation Backstack State
    private val _backStack = MutableStateFlow<List<ActiveScreen>>(listOf(ActiveScreen.DASHBOARD))
    val currentScreen: StateFlow<ActiveScreen> = _backStack
        .map { it.lastOrNull() ?: ActiveScreen.DASHBOARD }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ActiveScreen.DASHBOARD)

    val canNavigateBack: Boolean
        get() = _backStack.value.size > 1

    // Cold-start Animated Splash State (survives config changes so it only plays once per process launch)
    private val _showSplash = MutableStateFlow(true)
    val showSplash: StateFlow<Boolean> = _showSplash.asStateFlow()

    fun dismissSplash() {
        _showSplash.value = false
    }

    // Smart Rate & Share Dialog State
    private val _showRateShareDialog = MutableStateFlow(false)
    val showRateShareDialog: StateFlow<Boolean> = _showRateShareDialog.asStateFlow()

    // Event emitted on positive milestones so MainActivity can evaluate Play In-App Review
    private val _reviewPositiveActionEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val reviewPositiveActionEvent: SharedFlow<Unit> = _reviewPositiveActionEvent.asSharedFlow()

    private val _selectedGame = MutableStateFlow<GameItem?>(null)
    val selectedGame: StateFlow<GameItem?> = _selectedGame.asStateFlow()

    private val _selectedSession = MutableStateFlow<GameSession?>(null)
    val selectedSession: StateFlow<GameSession?> = _selectedSession.asStateFlow()

    // Live Stats
    private val _liveStats = MutableStateFlow(LiveDeviceStats())
    val liveStats: StateFlow<LiveDeviceStats> = _liveStats.asStateFlow()

    // Game Mode State
    private val _gameModeState = MutableStateFlow(GameModeState())
    val gameModeState: StateFlow<GameModeState> = _gameModeState.asStateFlow()

    // HUD Settings
    private val _hudSettings = MutableStateFlow(HudSettings())
    val hudSettings: StateFlow<HudSettings> = _hudSettings.asStateFlow()

    // Live FPS Counter & Frame-Pacing Telemetry (v1.8.0)
    private val _framePacingSnapshot = MutableStateFlow(com.example.system.FramePacingSnapshot())
    val framePacingSnapshot: StateFlow<com.example.system.FramePacingSnapshot> = _framePacingSnapshot.asStateFlow()
    private var framePacingMonitor: com.example.system.FramePacingMonitor? = null

    // Starred Favorite Games (persisted in library_prefs to preserve Room schema compatibility)
    private val _favoritePackages = MutableStateFlow<Set<String>>(emptySet())
    val favoritePackages: StateFlow<Set<String>> = _favoritePackages.asStateFlow()

    // Per-Game Crosshair Overrides (persisted in game_crosshair_prefs)
    private val _gameCrosshairOverrides = MutableStateFlow<Map<String, GameCrosshairOverride>>(emptyMap())
    val gameCrosshairOverrides: StateFlow<Map<String, GameCrosshairOverride>> = _gameCrosshairOverrides.asStateFlow()

    // Weekly Playtime Goal (persisted in goals_prefs)
    private val _weeklyGoalMinutes = MutableStateFlow(GamingGoalsEvaluator.DEFAULT_WEEKLY_GOAL_MINUTES)
    val weeklyGoalMinutes: StateFlow<Int> = _weeklyGoalMinutes.asStateFlow()

    // GFX Recommendations
    private val _gfxRecommendation = MutableStateFlow(GfxRecommendation())
    val gfxRecommendation: StateFlow<GfxRecommendation> = _gfxRecommendation.asStateFlow()

    // Reflex Trainer States
    private val _reflexDrillType = MutableStateFlow(ReflexDrillType.REACTION_SPEED)
    val reflexDrillType: StateFlow<ReflexDrillType> = _reflexDrillType.asStateFlow()

    // Reaction Drill State
    private val _reactionState = MutableStateFlow(ReactionState.IDLE)
    val reactionState: StateFlow<ReactionState> = _reactionState.asStateFlow()
    private val _reactionTimeResultMs = MutableStateFlow<Long?>(null)
    val reactionTimeResultMs: StateFlow<Long?> = _reactionTimeResultMs.asStateFlow()
    private var reactionStartTimeNano: Long = 0L
    private var reactionJob: Job? = null

    // Target Blitz State
    private val _blitzTargets = MutableStateFlow<List<TargetPosition>>(emptyList())
    val blitzTargets: StateFlow<List<TargetPosition>> = _blitzTargets.asStateFlow()
    private val _blitzRemainingCount = MutableStateFlow(12)
    val blitzRemainingCount: StateFlow<Int> = _blitzRemainingCount.asStateFlow()
    private val _blitzTimeElapsedMs = MutableStateFlow(0L)
    val blitzTimeElapsedMs: StateFlow<Long> = _blitzTimeElapsedMs.asStateFlow()
    private val _isBlitzActive = MutableStateFlow(false)
    val isBlitzActive: StateFlow<Boolean> = _isBlitzActive.asStateFlow()
    private val _blitzFinalScore = MutableStateFlow<Long?>(null)
    val blitzFinalScore: StateFlow<Long?> = _blitzFinalScore.asStateFlow()
    private val _isNewPersonalBest = MutableStateFlow(false)
    val isNewPersonalBest: StateFlow<Boolean> = _isNewPersonalBest.asStateFlow()
    private var blitzTimerJob: Job? = null
    private var blitzStartTimeRealtime: Long = 0L
    private var lastTargetX = 0.5f
    private var lastTargetY = 0.5f

    // Gridshot Precision 3x3 Drill State & Haptics Preference
    private val _gridshotState = MutableStateFlow(GridshotState())
    val gridshotState: StateFlow<GridshotState> = _gridshotState.asStateFlow()
    private var gridshotTimerJob: Job? = null
    private var gridshotStartTimeRealtime: Long = 0L

    private val _isReflexHapticsEnabled = MutableStateFlow(true)
    val isReflexHapticsEnabled: StateFlow<Boolean> = _isReflexHapticsEnabled.asStateFlow()

    private val _isReflexAudioEnabled = MutableStateFlow(true)
    val isReflexAudioEnabled: StateFlow<Boolean> = _isReflexAudioEnabled.asStateFlow()
    private val reflexAudioFeedback = ReflexAudioFeedback()

    private val _trackingState = MutableStateFlow(TrackingDrillState())
    val trackingState: StateFlow<TrackingDrillState> = _trackingState.asStateFlow()
    private var trackingTimerJob: Job? = null
    private var trackingStartTimeRealtime: Long = 0L
    @Volatile
    private var trackingPointerDown = false
    @Volatile
    private var trackingPointerX = 0.5f
    @Volatile
    private var trackingPointerY = 0.5f

    private val _dailyWarmupState = MutableStateFlow(DailyWarmupState())
    val dailyWarmupState: StateFlow<DailyWarmupState> = _dailyWarmupState.asStateFlow()

    // In-App Active Session Tracker (fallback when external package cannot be launched directly)
    private val _isSimulatedGamingSession = MutableStateFlow(false)
    val isSimulatedGamingSession: StateFlow<Boolean> = _isSimulatedGamingSession.asStateFlow()
    private val _simulatedElapsedSeconds = MutableStateFlow(0L)
    val simulatedElapsedSeconds: StateFlow<Long> = _simulatedElapsedSeconds.asStateFlow()
    private var sessionSimStartTime: Long = 0L
    private var simSessionJob: Job? = null
    private val simPingSamples = CopyOnWriteArrayList<Int>()
    @Volatile
    private var simMinRam = 100
    @Volatile
    private var simPeakTemp = 0f

    // Data streams from Room
    val launcherGames: StateFlow<List<GameItem>>
    val allInstalledGames: StateFlow<List<GameItem>>
    val allSessions: StateFlow<List<GameSession>>
    val bestReactionScore: StateFlow<Long?>
    val bestBlitzScore: StateFlow<Long?>
    val bestGridshotScore: StateFlow<Long?>
    val reactionHistory: StateFlow<List<ReflexScore>>
    val blitzHistory: StateFlow<List<ReflexScore>>
    val gridshotHistory: StateFlow<List<ReflexScore>>
    val trackingHistory: StateFlow<List<ReflexScore>>
    val bestTrackingAccuracyPercent: StateFlow<Int?>
    val averageTrackingAccuracyPercent: StateFlow<Int?>
    val averageReactionScore: StateFlow<Long?>
    val averageBlitzScore: StateFlow<Long?>
    val averageGridshotScore: StateFlow<Long?>
    val reactionAttemptCount: StateFlow<Int>
    val blitzAttemptCount: StateFlow<Int>
    val gridshotAttemptCount: StateFlow<Int>
    val trackingAttemptCount: StateFlow<Int>
    val totalReflexScoreCount: StateFlow<Int>

    init {
        val database = GameDatabase.getInstance(application)
        repository = GameRepository(database.gameDao())
        deviceMonitor = DeviceMonitor(application)
        launcherHelper = PlayVitalsHelper(application)
        gameModeManager = GameModeManager(application)

        launcherGames = repository.launcherGames.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
        allInstalledGames = repository.allGames.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
        allSessions = repository.allSessions.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
        bestReactionScore = repository.bestReactionScore.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), null
        )
        bestBlitzScore = repository.bestBlitzScore.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), null
        )
        bestGridshotScore = repository.bestGridshotScore.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), null
        )
        reactionHistory = repository.getRecentReflexScores("REACTION_SPEED", 30).stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
        blitzHistory = repository.getRecentReflexScores("TARGET_BLITZ", 30).stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
        gridshotHistory = repository.getRecentReflexScores("GRIDSHOT_PRECISION", 30).stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
        trackingHistory = repository.getRecentReflexScores("TARGET_TRACKING", 30).stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
        bestTrackingAccuracyPercent = trackingHistory
            .map { list -> list.maxOfOrNull { it.accuracyPercent.roundToInt() } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        averageTrackingAccuracyPercent = trackingHistory
            .map { list -> if (list.isEmpty()) null else list.map { it.accuracyPercent }.average().roundToInt() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        averageReactionScore = repository.getAverageReflexScore("REACTION_SPEED")
            .map { it?.roundToInt()?.toLong() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        averageBlitzScore = repository.getAverageReflexScore("TARGET_BLITZ")
            .map { it?.roundToInt()?.toLong() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        averageGridshotScore = repository.getAverageReflexScore("GRIDSHOT_PRECISION")
            .map { it?.roundToInt()?.toLong() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        reactionAttemptCount = repository.getReflexAttemptCount("REACTION_SPEED").stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), 0
        )
        blitzAttemptCount = repository.getReflexAttemptCount("TARGET_BLITZ").stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), 0
        )
        gridshotAttemptCount = repository.getReflexAttemptCount("GRIDSHOT_PRECISION").stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), 0
        )
        trackingAttemptCount = repository.getReflexAttemptCount("TARGET_TRACKING").stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), 0
        )
        totalReflexScoreCount = repository.totalReflexScoreCount.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), 0
        )

        // Immediately seed initial device stats so UI never starts at all zeros
        _liveStats.value = deviceMonitor.readCurrentStats(0)

        loadSavedHudSettings()
        loadSavedFavoritePackages()
        _gameCrosshairOverrides.value = GameCrosshairOverrides.loadAll(application)
        loadWeeklyGoalMinutes()
        loadSavedGameModeState()
        loadSavedAiEngineConfig()
        val reflexPrefs = application.getSharedPreferences("reflex_prefs", Context.MODE_PRIVATE)
        _isReflexHapticsEnabled.value = reflexPrefs.getBoolean("haptics_enabled", true)
        _isReflexAudioEnabled.value = reflexPrefs.getBoolean("audio_cues_enabled", true)
        loadDailyWarmupState()
        checkInitialOnboardingAndPrompts()
        performBackgroundGameScan()
        startDynamicShortcutSync()
        startLiveStatsPolling()
        startFramePacingMonitor()
        computeGfxRecommendations()
    }

    private fun startFramePacingMonitor() {
        framePacingMonitor?.stop()
        framePacingMonitor = com.example.system.FramePacingMonitor(
            targetRefreshHzProvider = { _liveStats.value.screenRefreshRateHz.takeIf { it > 0 } ?: 60 },
            onSnapshotUpdated = { snapshot -> _framePacingSnapshot.value = snapshot }
        )
        framePacingMonitor?.start()
    }

    private fun checkInitialOnboardingAndPrompts() {
        val prefs = getApplication<Application>().getSharedPreferences("app_user_feedback_prefs", Context.MODE_PRIVATE)
        val hasCompletedOnboarding = prefs.getBoolean("has_completed_onboarding", false)
        if (!hasCompletedOnboarding) {
            _backStack.value = listOf(ActiveScreen.ONBOARDING)
        }

        val appLaunchCount = prefs.getInt("app_launch_count", 0) + 1
        prefs.edit().putInt("app_launch_count", appLaunchCount).apply()

        if (hasCompletedOnboarding) {
            checkSmartRateShareTrigger()
        }
    }

    fun completeOnboarding() {
        val prefs = getApplication<Application>().getSharedPreferences("app_user_feedback_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("has_completed_onboarding", true).apply()
        _backStack.value = listOf(ActiveScreen.DASHBOARD)
    }

    fun openOnboarding() {
        navigateTo(ActiveScreen.ONBOARDING)
    }

    fun checkSmartRateShareTrigger() {
        val prefs = getApplication<Application>().getSharedPreferences("app_user_feedback_prefs", Context.MODE_PRIVATE)
        val hasRatedOrShared = prefs.getBoolean("has_rated_or_shared", false)
        val neverAskAgain = prefs.getBoolean("never_ask_again", false)
        val lastPrompt = prefs.getLong("last_prompt_timestamp", 0L)
        val launchCount = prefs.getInt("app_launch_count", 0)
        val boostCount = prefs.getInt("boost_count", 0)
        val sessionCount = prefs.getInt("completed_session_count", 0)

        if (hasRatedOrShared || neverAskAgain) return

        val now = System.currentTimeMillis()
        val hoursSinceLastPrompt = (now - lastPrompt) / (1000 * 60 * 60)

        if (hoursSinceLastPrompt >= 24 && (sessionCount >= 2 || boostCount >= 3 || launchCount >= 3)) {
            _showRateShareDialog.value = true
            prefs.edit().putLong("last_prompt_timestamp", now).apply()
        }
    }

    fun recordBoostAction() {
        val prefs = getApplication<Application>().getSharedPreferences("app_user_feedback_prefs", Context.MODE_PRIVATE)
        val current = prefs.getInt("boost_count", 0) + 1
        prefs.edit().putInt("boost_count", current).apply()
        _reviewPositiveActionEvent.tryEmit(Unit)
        checkSmartRateShareTrigger()
    }

    fun recordSessionCompleteAction() {
        val prefs = getApplication<Application>().getSharedPreferences("app_user_feedback_prefs", Context.MODE_PRIVATE)
        val current = prefs.getInt("completed_session_count", 0) + 1
        prefs.edit().putInt("completed_session_count", current).apply()
        _reviewPositiveActionEvent.tryEmit(Unit)
        checkSmartRateShareTrigger()
    }

    fun openRateShareDialogManually() {
        _showRateShareDialog.value = true
    }

    fun dismissRateShareDialog() {
        _showRateShareDialog.value = false
    }

    fun onRateAppClicked(context: Context) {
        val prefs = context.getSharedPreferences("app_user_feedback_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("has_rated_or_shared", true).apply()
        _showRateShareDialog.value = false
        com.example.review.InAppReviewAndShareManager(context).openPlayStoreForManualRating(context)
    }

    fun onShareAppClicked(context: Context) {
        val prefs = context.getSharedPreferences("app_user_feedback_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("has_rated_or_shared", true).apply()
        _showRateShareDialog.value = false
        try {
            com.example.review.InAppReviewAndShareManager(context).shareApp(context)
        } catch (_: Exception) {
        }
    }

    fun onRemindRateLater() {
        val prefs = getApplication<Application>().getSharedPreferences("app_user_feedback_prefs", Context.MODE_PRIVATE)
        prefs.edit().putLong("last_prompt_timestamp", System.currentTimeMillis()).apply()
        _showRateShareDialog.value = false
    }

    fun onNeverAskRateAgain() {
        val prefs = getApplication<Application>().getSharedPreferences("app_user_feedback_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("never_ask_again", true).apply()
        _showRateShareDialog.value = false
    }

    private fun loadSavedHudSettings() {
        val prefs = getApplication<Application>().getSharedPreferences("hud_prefs", Context.MODE_PRIVATE)
        val styleName = prefs.getString("visual_style", HudVisualStyle.CYBERPUNK_NEON.name)
        val style = HudVisualStyle.entries.firstOrNull { it.name == styleName } ?: HudVisualStyle.CYBERPUNK_NEON
        val themeName = prefs.getString("theme_mode", ThemeMode.SYSTEM.name)
        val theme = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM

        val crosshairStyleName = prefs.getString("crosshair_style", CrosshairStyle.CROSS.name)
        val crosshairStyle = CrosshairStyle.entries.firstOrNull { it.name == crosshairStyleName } ?: CrosshairStyle.CROSS

        _hudSettings.value = HudSettings(
            isHudMasterEnabled = prefs.getBoolean("hud_master_enabled", true),
            visualStyle = style,
            themeMode = theme,
            isAutoRefreshRateLimiterEnabled = prefs.getBoolean("auto_refresh_limiter", false),
            lowBatteryRefreshRateThreshold = prefs.getInt("low_battery_threshold", 20),
            limitedRefreshRateHz = prefs.getInt("limited_refresh_rate", 60),
            showFreeRam = prefs.getBoolean("show_free_ram", true),
            showNetworkLatency = prefs.getBoolean("show_latency", true),
            showScreenRefreshRate = prefs.getBoolean("show_refresh_rate", true),
            showBatteryTemp = prefs.getBoolean("show_battery_temp", true),
            showBatteryLevel = prefs.getBoolean("show_battery_level", true),
            showFpsMeter = prefs.getBoolean("show_fps_meter", true),
            backgroundOpacity = prefs.getFloat("bg_opacity", 0.85f),
            textSizeScale = prefs.getFloat("text_size_scale", 1.0f),
            warnLowRamThreshold = prefs.getInt("warn_low_ram", 15),
            warnHighTempThreshold = prefs.getFloat("warn_high_temp", 40.0f),
            warnHighPingThreshold = prefs.getInt("warn_high_ping", 90),
            isLiveHudAlertsEnabled = prefs.getBoolean("live_hud_alerts_enabled", true),
            hudPositionX = prefs.getInt("hud_x", -1),
            hudPositionY = prefs.getInt("hud_y", -1),
            isCrosshairEnabled = prefs.getBoolean("crosshair_enabled", false),
            crosshairStyle = crosshairStyle,
            crosshairColorHex = prefs.getLong("crosshair_color_hex", CrosshairColorPreset.NEON_GREEN.colorHex),
            crosshairSizeDp = prefs.getFloat("crosshair_size_dp", 26f).coerceIn(16f, 48f),
            crosshairOpacity = prefs.getFloat("crosshair_opacity", 0.85f).coerceIn(0.3f, 1.0f),
            crosshairThicknessDp = prefs.getFloat("crosshair_thickness_dp", 2.0f).coerceIn(1.0f, 4.0f),
            breakReminderMinutes = prefs.getInt("break_reminder_minutes", 0).coerceIn(0, 180)
        )
    }

    private fun saveHudSettingsToPrefs(settings: HudSettings) {
        val prefs = getApplication<Application>().getSharedPreferences("hud_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("hud_master_enabled", settings.isHudMasterEnabled)
            .putString("visual_style", settings.visualStyle.name)
            .putString("theme_mode", settings.themeMode.name)
            .putBoolean("auto_refresh_limiter", settings.isAutoRefreshRateLimiterEnabled)
            .putInt("low_battery_threshold", settings.lowBatteryRefreshRateThreshold)
            .putInt("limited_refresh_rate", settings.limitedRefreshRateHz)
            .putBoolean("show_free_ram", settings.showFreeRam)
            .putBoolean("show_latency", settings.showNetworkLatency)
            .putBoolean("show_refresh_rate", settings.showScreenRefreshRate)
            .putBoolean("show_battery_temp", settings.showBatteryTemp)
            .putBoolean("show_battery_level", settings.showBatteryLevel)
            .putBoolean("show_fps_meter", settings.showFpsMeter)
            .putFloat("bg_opacity", settings.backgroundOpacity)
            .putFloat("text_size_scale", settings.textSizeScale)
            .putInt("warn_low_ram", settings.warnLowRamThreshold)
            .putFloat("warn_high_temp", settings.warnHighTempThreshold)
            .putInt("warn_high_ping", settings.warnHighPingThreshold)
            .putBoolean("live_hud_alerts_enabled", settings.isLiveHudAlertsEnabled)
            .putBoolean("crosshair_enabled", settings.isCrosshairEnabled)
            .putString("crosshair_style", settings.crosshairStyle.name)
            .putLong("crosshair_color_hex", settings.crosshairColorHex)
            .putFloat("crosshair_size_dp", settings.crosshairSizeDp)
            .putFloat("crosshair_opacity", settings.crosshairOpacity)
            .putFloat("crosshair_thickness_dp", settings.crosshairThicknessDp)
            .putInt("break_reminder_minutes", settings.breakReminderMinutes)
            .apply()
    }

    fun updateGameCrosshairOverride(packageName: String, override: GameCrosshairOverride?) {
        if (packageName.isBlank()) return
        val updated = _gameCrosshairOverrides.value.toMutableMap()
        if (override == null || !override.hasAnyOverride) {
            updated.remove(packageName)
        } else {
            updated[packageName] = override
        }
        _gameCrosshairOverrides.value = updated
        GameCrosshairOverrides.saveAll(getApplication(), updated)
    }

    private fun loadSavedFavoritePackages() {
        val prefs = getApplication<Application>().getSharedPreferences("library_prefs", Context.MODE_PRIVATE)
        _favoritePackages.value = prefs.getStringSet("favorite_packages", emptySet())?.toSet() ?: emptySet()
    }

    private fun saveFavoritePackages(packages: Set<String>) {
        val prefs = getApplication<Application>().getSharedPreferences("library_prefs", Context.MODE_PRIVATE)
        prefs.edit().putStringSet("favorite_packages", packages.toSet()).apply()
    }

    fun toggleFavoriteGame(packageName: String) {
        if (packageName.isBlank()) return
        val updated = _favoritePackages.value.toMutableSet()
        if (!updated.add(packageName)) {
            updated.remove(packageName)
        }
        _favoritePackages.value = updated
        saveFavoritePackages(updated)
    }

    private fun loadWeeklyGoalMinutes() {
        val prefs = getApplication<Application>().getSharedPreferences("goals_prefs", Context.MODE_PRIVATE)
        val saved = prefs.getInt("weekly_goal_minutes", GamingGoalsEvaluator.DEFAULT_WEEKLY_GOAL_MINUTES)
        _weeklyGoalMinutes.value = saved.coerceAtLeast(60)
    }

    fun updateWeeklyGoalMinutes(minutes: Int) {
        val safe = minutes.coerceAtLeast(60)
        _weeklyGoalMinutes.value = safe
        val prefs = getApplication<Application>().getSharedPreferences("goals_prefs", Context.MODE_PRIVATE)
        prefs.edit().putInt("weekly_goal_minutes", safe).apply()
    }

    private fun startDynamicShortcutSync() {
        viewModelScope.launch(Dispatchers.IO) {
            combine(allInstalledGames, _favoritePackages) { games, favorites ->
                games to favorites
            }
                .distinctUntilChanged()
                .collect { (games, favorites) ->
                    DynamicShortcutsHelper.updateFavoriteGameShortcuts(
                        context = getApplication(),
                        games = games,
                        favoritePackages = favorites
                    )
                }
        }
    }

    private fun loadSavedGameModeState() {
        val prefs = getApplication<Application>().getSharedPreferences("game_mode_prefs", Context.MODE_PRIVATE)
        val hasDnd = gameModeManager.isNotificationPolicyAccessGranted()
        _gameModeState.value = GameModeState(
            isGameModeEnabled = prefs.getBoolean("is_game_mode_enabled", false),
            clearMemoryEnabled = prefs.getBoolean("clear_memory", true),
            doNotDisturbEnabled = prefs.getBoolean("do_not_disturb", false) && hasDnd,
            keepScreenAwakeEnabled = prefs.getBoolean("keep_screen_awake", true),
            hasDndPermission = hasDnd
        )
    }

    private fun saveGameModeStateToPrefs(state: GameModeState) {
        val prefs = getApplication<Application>().getSharedPreferences("game_mode_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("is_game_mode_enabled", state.isGameModeEnabled)
            .putBoolean("clear_memory", state.clearMemoryEnabled)
            .putBoolean("do_not_disturb", state.doNotDisturbEnabled)
            .putBoolean("keep_screen_awake", state.keepScreenAwakeEnabled)
            .apply()
    }

    fun refreshDndPermission() {
        val hasDnd = gameModeManager.isNotificationPolicyAccessGranted()
        val current = _gameModeState.value
        val updated = current.copy(
            hasDndPermission = hasDnd,
            doNotDisturbEnabled = current.doNotDisturbEnabled && hasDnd
        )
        _gameModeState.value = updated
        saveGameModeStateToPrefs(updated)
    }

    fun refreshGameModeStateFromPrefs() {
        val prefs = getApplication<Application>().getSharedPreferences("game_mode_prefs", Context.MODE_PRIVATE)
        val hasDnd = gameModeManager.isNotificationPolicyAccessGranted()
        val current = _gameModeState.value
        _gameModeState.value = current.copy(
            isGameModeEnabled = prefs.getBoolean("is_game_mode_enabled", current.isGameModeEnabled),
            clearMemoryEnabled = prefs.getBoolean("clear_memory", current.clearMemoryEnabled),
            doNotDisturbEnabled = prefs.getBoolean("do_not_disturb", current.doNotDisturbEnabled) && hasDnd,
            keepScreenAwakeEnabled = prefs.getBoolean("keep_screen_awake", current.keepScreenAwakeEnabled),
            hasDndPermission = hasDnd
        )
    }

    fun openDndPermissionSettings() {
        gameModeManager.openNotificationPolicySettings()
    }

    fun performBackgroundGameScan() {
        viewModelScope.launch(Dispatchers.IO) {
            _isScanningPackageManager.value = true
            try {
                val detected = launcherHelper.getAllInstalledLaunchableApps()
                _scannedGameCount.value = detected.count { it.isAutoDetected }
                repository.insertGames(detected)
                if (detected.isNotEmpty()) {
                    repository.pruneUninstalledUnusedGames(detected.map { it.packageName }.toSet())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isScanningPackageManager.value = false
            }
        }
    }

    private fun loadSavedAiEngineConfig() {
        val prefs = getApplication<Application>().getSharedPreferences("ai_engine_prefs", Context.MODE_PRIVATE)
        val modeName = prefs.getString("ai_mode", AiEngineMode.LOCAL_SMART.name)
        val mode = AiEngineMode.entries.firstOrNull { it.name == modeName } ?: AiEngineMode.LOCAL_SMART
        val tierName = prefs.getString("byok_model_tier", ByokModelTier.FLASH_LITE.name)
        val tier = ByokModelTier.entries.firstOrNull { it.name == tierName } ?: ByokModelTier.FLASH_LITE
        val savedKey = prefs.getString("byok_api_key", "") ?: ""
        _aiEngineConfig.value = AiEngineConfig(
            mode = mode,
            byokApiKey = savedKey,
            modelTier = tier
        )
    }

    private fun saveAiEngineConfig(config: AiEngineConfig) {
        _aiEngineConfig.value = config
        val prefs = getApplication<Application>().getSharedPreferences("ai_engine_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("ai_mode", config.mode.name)
            .putString("byok_api_key", config.byokApiKey)
            .putString("byok_model_tier", config.modelTier.name)
            .apply()
    }

    fun setAiEngineMode(mode: AiEngineMode) {
        saveAiEngineConfig(_aiEngineConfig.value.copy(mode = mode))
        _byokTestResult.value = null
    }

    fun setByokModelTier(tier: ByokModelTier) {
        saveAiEngineConfig(_aiEngineConfig.value.copy(modelTier = tier))
        geminiHardwareAdvisor.clearCache()
    }

    fun saveByokApiKey(rawKey: String) {
        val trimmed = rawKey.trim()
        val nextMode = if (trimmed.isNotEmpty()) AiEngineMode.BYOK_GEMINI else AiEngineMode.LOCAL_SMART
        saveAiEngineConfig(_aiEngineConfig.value.copy(byokApiKey = trimmed, mode = nextMode))
        geminiHardwareAdvisor.clearCache()
        _byokTestResult.value = null
    }

    fun clearByokApiKey() {
        saveAiEngineConfig(_aiEngineConfig.value.copy(byokApiKey = "", mode = AiEngineMode.LOCAL_SMART))
        geminiHardwareAdvisor.clearCache()
        _byokTestResult.value = null
    }

    fun clearByokTestResult() {
        _byokTestResult.value = null
    }

    fun testByokApiKey(candidateKey: String) {
        viewModelScope.launch {
            _isTestingByokKey.value = true
            _byokTestResult.value = null
            val res = geminiHardwareAdvisor.testByokApiKey(candidateKey, _aiEngineConfig.value.modelTier)
            _byokTestResult.value = res
            _isTestingByokKey.value = false
        }
    }

    fun selectGfxTargetGame(game: GameItem?) {
        _selectedGfxGame.value = game
        _geminiAdviceResult.value = null
    }

    fun generateGeminiHardwareAdvice(customQuestion: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            _isGeneratingGeminiAdvice.value = true
            val result = if (!customQuestion.isNullOrBlank()) {
                geminiHardwareAdvisor.askPerformanceQuestion(
                    question = customQuestion,
                    stats = _liveStats.value,
                    targetGame = _selectedGfxGame.value,
                    sessions = allSessions.value,
                    config = _aiEngineConfig.value
                )
            } else {
                geminiHardwareAdvisor.getHardwareOptimizationTips(
                    stats = _liveStats.value,
                    targetGame = _selectedGfxGame.value,
                    sessions = allSessions.value,
                    config = _aiEngineConfig.value
                )
            }
            _geminiAdviceResult.value = result
            _isGeneratingGeminiAdvice.value = false
        }
    }

    fun generateSessionAiBrief(session: GameSession) {
        viewModelScope.launch(Dispatchers.IO) {
            _isGeneratingSessionAdvice.value = true
            lastAnalyzedSessionId = session.id
            val gameHistory = allSessions.value.filter { it.packageName == session.packageName }
            val result = geminiHardwareAdvisor.analyzeSessionReport(
                session = session,
                stats = _liveStats.value,
                gameHistory = gameHistory,
                config = _aiEngineConfig.value
            )
            _sessionAiAdviceResult.value = result
            _isGeneratingSessionAdvice.value = false
        }
    }

    fun getReflexCoachSummary(
        drillType: ReflexDrillType,
        scores: List<ReflexScore>,
        bestMs: Long?,
        avgMs: Long?
    ): String {
        val app = getApplication<Application>()
        val label = when (drillType) {
            ReflexDrillType.REACTION_SPEED -> app.getString(R.string.drill_reaction_label)
            ReflexDrillType.TARGET_BLITZ -> app.getString(R.string.drill_blitz_label)
            ReflexDrillType.GRIDSHOT_PRECISION -> app.getString(R.string.drill_gridshot_label)
            ReflexDrillType.TARGET_TRACKING -> app.getString(R.string.drill_tracking_label)
        }
        return geminiHardwareAdvisor.analyzeReflexProgress(
            drillLabel = label,
            scores = scores,
            bestMs = bestMs,
            avgMs = avgMs,
            isSeconds = drillType == ReflexDrillType.TARGET_BLITZ
        )
    }

    fun exportFullLocalBackup(context: Context) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            val (file, sessionCount) = withContext(Dispatchers.IO) {
                val sessionsSnapshot = repository.getAllSessionsSnapshot()
                val gamesSnapshot = repository.getAllGamesSnapshot()
                val reflexSnapshot = repository.getAllReflexScoresSnapshot()
                val created = ExportReportHelper.createFullBackupJsonFile(
                    context = context,
                    sessions = sessionsSnapshot,
                    games = gamesSnapshot,
                    reflexScores = reflexSnapshot,
                    hudSettings = _hudSettings.value,
                    gameModeState = _gameModeState.value,
                    favoritePackages = _favoritePackages.value,
                    gameCrosshairOverrides = _gameCrosshairOverrides.value
                )
                created to sessionsSnapshot.size
            }
            _isBackupBusy.value = false
            if (file != null) {
                ExportReportHelper.shareFile(
                    context = context,
                    file = file,
                    mimeType = "application/json",
                    title = context.getString(R.string.export_backup_title)
                )
                showBackupStatus(context.getString(R.string.backup_ready_fmt, sessionCount))
            } else {
                showBackupStatus(context.getString(R.string.backup_failed))
            }
        }
    }

    fun saveBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            val (success, counts) = withContext(Dispatchers.IO) {
                val sessionsSnapshot = repository.getAllSessionsSnapshot()
                val gamesSnapshot = repository.getAllGamesSnapshot()
                val reflexSnapshot = repository.getAllReflexScoresSnapshot()
                val json = ExportReportHelper.buildFullBackupJson(
                    sessions = sessionsSnapshot,
                    games = gamesSnapshot,
                    reflexScores = reflexSnapshot,
                    hudSettings = _hudSettings.value,
                    gameModeState = _gameModeState.value,
                    favoritePackages = _favoritePackages.value,
                    gameCrosshairOverrides = _gameCrosshairOverrides.value
                )
                val ok = ExportReportHelper.writeBackupJsonToUri(context, uri, json)
                ok to Triple(gamesSnapshot.size, sessionsSnapshot.size, reflexSnapshot.size)
            }
            _isBackupBusy.value = false
            if (success) {
                showBackupStatus(
                    context.getString(
                        R.string.backup_saved_summary_fmt,
                        counts.first,
                        counts.second,
                        counts.third
                    )
                )
            } else {
                showBackupStatus(context.getString(R.string.backup_failed))
            }
        }
    }

    fun prepareRestoreFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            val parsed = withContext(Dispatchers.IO) {
                ExportReportHelper.readAndParseBackupUri(context, uri, _hudSettings.value)
            }
            _isBackupBusy.value = false
            if (parsed != null) {
                _pendingRestoreBundle.value = parsed
            } else {
                showBackupStatus(context.getString(R.string.restore_invalid_file))
            }
        }
    }

    fun dismissPendingRestore() {
        _pendingRestoreBundle.value = null
    }

    fun confirmRestoreBackup(context: Context) {
        val bundle = _pendingRestoreBundle.value ?: return
        _pendingRestoreBundle.value = null
        viewModelScope.launch {
            _isBackupBusy.value = true
            val restoredCounts = withContext(Dispatchers.IO) {
                repository.restoreBackupData(
                    games = bundle.games,
                    sessions = bundle.sessions,
                    reflexScores = bundle.reflexScores
                )
            }
            bundle.hudSettings?.let { restoredHud ->
                _hudSettings.value = restoredHud
                saveHudSettingsToPrefs(restoredHud)
            }
            if (bundle.favoritePackages.isNotEmpty()) {
                val mergedFavorites = _favoritePackages.value + bundle.favoritePackages
                _favoritePackages.value = mergedFavorites
                saveFavoritePackages(mergedFavorites)
            }
            if (bundle.gameCrosshairOverrides.isNotEmpty()) {
                val mergedOverrides = _gameCrosshairOverrides.value + bundle.gameCrosshairOverrides
                _gameCrosshairOverrides.value = mergedOverrides
                GameCrosshairOverrides.saveAll(getApplication(), mergedOverrides)
            }
            val currentGm = _gameModeState.value
            val hasDnd = gameModeManager.isNotificationPolicyAccessGranted()
            val updatedGm = currentGm.copy(
                isGameModeEnabled = bundle.gameModeEnabled ?: currentGm.isGameModeEnabled,
                clearMemoryEnabled = bundle.gameModeClearMemory ?: currentGm.clearMemoryEnabled,
                doNotDisturbEnabled = (bundle.gameModeDnd ?: currentGm.doNotDisturbEnabled) && hasDnd,
                keepScreenAwakeEnabled = bundle.gameModeKeepAwake ?: currentGm.keepScreenAwakeEnabled,
                hasDndPermission = hasDnd
            )
            _gameModeState.value = updatedGm
            saveGameModeStateToPrefs(updatedGm)
            _isBackupBusy.value = false
            showBackupStatus(
                context.getString(
                    R.string.restore_success_fmt,
                    restoredCounts.first,
                    restoredCounts.second,
                    restoredCounts.third
                )
            )
        }
    }

    private fun showBackupStatus(message: String) {
        viewModelScope.launch {
            _exportStatusMessage.value = message
            delay(4500)
            if (_exportStatusMessage.value == message) {
                _exportStatusMessage.value = null
            }
        }
    }

    private fun startLiveStatsPolling() {
        viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                val ping = deviceMonitor.measureNetworkLatency()
                val current = deviceMonitor.readCurrentStats(ping)
                _liveStats.value = current
                if (_isSimulatedGamingSession.value) {
                    if (ping > 0) simPingSamples.add(ping)
                    simMinRam = minOf(simMinRam, current.freeRamPercent)
                    simPeakTemp = if (simPeakTemp == 0f) current.batteryTempC else maxOf(simPeakTemp, current.batteryTempC)
                }
                delay(2000)
            }
        }
    }

    // Navigation methods with proper backstack & adaptive top-level tab switching
    fun selectTopLevelTab(tab: ActiveScreen) {
        val leaving = _backStack.value.lastOrNull()
        if (leaving == tab) return
        if (leaving == ActiveScreen.REFLEX_TRAINER) {
            resetReflexDrills()
        }
        _backStack.value = if (tab == ActiveScreen.DASHBOARD) {
            listOf(ActiveScreen.DASHBOARD)
        } else {
            listOf(ActiveScreen.DASHBOARD, tab)
        }
    }

    fun navigateTo(screen: ActiveScreen) {
        val leaving = _backStack.value.lastOrNull()
        if (leaving == ActiveScreen.REFLEX_TRAINER && screen != ActiveScreen.REFLEX_TRAINER) {
            resetReflexDrills()
        }
        if (screen == ActiveScreen.DASHBOARD) {
            _backStack.value = listOf(ActiveScreen.DASHBOARD)
        } else if (leaving != screen) {
            _backStack.value = _backStack.value + screen
        }
    }

    fun navigateBack() {
        val current = _backStack.value
        if (current.size > 1) {
            val leaving = current.last()
            if (leaving == ActiveScreen.REFLEX_TRAINER) {
                resetReflexDrills()
            }
            _backStack.value = current.dropLast(1)
        } else if (current.lastOrNull() != ActiveScreen.DASHBOARD) {
            _backStack.value = listOf(ActiveScreen.DASHBOARD)
        }
    }

    fun openGameDetail(game: GameItem) {
        _selectedGame.value = game
        navigateTo(ActiveScreen.GAME_DETAIL)
    }

    fun openSessionReport(session: GameSession) {
        if (lastAnalyzedSessionId != session.id) {
            _sessionAiAdviceResult.value = null
            lastAnalyzedSessionId = session.id
        }
        _selectedSession.value = session
        navigateTo(ActiveScreen.SESSION_REPORT)
    }

    fun openSessionReportByPackage(pkg: String) {
        _showSplash.value = false
        viewModelScope.launch {
            val sessions = repository.getSessionsForGame(pkg).first()
            if (sessions.isNotEmpty()) {
                openSessionReport(sessions.first())
                checkSmartRateShareTrigger()
            }
        }
    }

    fun launchGameByPackage(pkg: String) {
        if (pkg.isBlank()) return
        _showSplash.value = false
        viewModelScope.launch {
            val game = repository.allGames.first().find { it.packageName == pkg }
            if (game != null) {
                launchGame(game)
            }
        }
    }

    fun updateSessionNotes(sessionId: Long, notes: String, matchTagsCsv: String) {
        if (sessionId == 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateSessionNotes(sessionId, notes, matchTagsCsv)
            val current = _selectedSession.value
            if (current != null && current.id == sessionId) {
                _selectedSession.value = current.copy(notes = notes, matchTagsCsv = matchTagsCsv)
            }
        }
    }

    fun deleteSession(session: GameSession, navigateBackIfSelected: Boolean = false) {
        if (session.id == 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSession(session)
            withContext(Dispatchers.Main) {
                val selected = _selectedSession.value
                if (selected != null && selected.id == session.id) {
                    _selectedSession.value = null
                    _sessionAiAdviceResult.value = null
                    if (navigateBackIfSelected && _backStack.value.lastOrNull() == ActiveScreen.SESSION_REPORT) {
                        navigateBack()
                    }
                }
            }
        }
    }

    // Game Actions with Per-Game Profile Resolution
    fun launchGame(game: GameItem) {
        val app = getApplication<Application>()
        _selectedGame.value = game

        val gm = _gameModeState.value
        val profile = game.resolveProfile(
            globalHud = _hudSettings.value,
            globalGameModeEnabled = gm.isGameModeEnabled,
            globalClearRam = gm.clearMemoryEnabled,
            globalDnd = gm.doNotDisturbEnabled,
            globalKeepAwake = gm.keepScreenAwakeEnabled
        )

        if (profile.clearRamOnLaunch) {
            viewModelScope.launch(Dispatchers.IO) {
                cleanBackgroundProcessesAndReturn()
            }
        }

        val globalHoldingDnd = gm.isGameModeEnabled && gm.doNotDisturbEnabled
        var temporaryDndActivated = false
        if (profile.enableDndOnLaunch && !globalHoldingDnd && gameModeManager.isNotificationPolicyAccessGranted()) {
            gameModeManager.enableDoNotDisturb()
            temporaryDndActivated = true
        }

        if (game.isHudEnabled && _hudSettings.value.isHudMasterEnabled && Settings.canDrawOverlays(app)) {
            try {
                val effectiveHud = profile.effectiveHudSettings
                val crosshairOverride = _gameCrosshairOverrides.value[game.packageName]
                val serviceIntent = Intent(app, HudOverlayService::class.java).apply {
                    putExtra(HudOverlayService.EXTRA_GAME_PACKAGE, game.packageName)
                    putExtra(HudOverlayService.EXTRA_GAME_TITLE, game.displayName)
                    putExtra(HudOverlayService.EXTRA_PROFILE_PRESET, profile.preset.name)
                    putExtra(HudOverlayService.EXTRA_HUD_STYLE, effectiveHud.visualStyle.name)
                    putExtra(HudOverlayService.EXTRA_HUD_OPACITY, effectiveHud.backgroundOpacity)
                    putExtra(HudOverlayService.EXTRA_HUD_ECO_LIMITER, effectiveHud.isAutoRefreshRateLimiterEnabled)
                    putExtra(HudOverlayService.EXTRA_HUD_START_MINIMIZED, profile.startHudMinimized)
                    putExtra(HudOverlayService.EXTRA_KEEP_SCREEN_AWAKE, profile.keepScreenAwake)
                    putExtra(HudOverlayService.EXTRA_RESTORE_DND_ON_STOP, temporaryDndActivated)
                    crosshairOverride?.enabled?.let {
                        putExtra(HudOverlayService.EXTRA_CROSSHAIR_ENABLED, it)
                    }
                    crosshairOverride?.style?.let {
                        putExtra(HudOverlayService.EXTRA_CROSSHAIR_STYLE, it.name)
                    }
                    crosshairOverride?.colorHex?.let {
                        putExtra(HudOverlayService.EXTRA_CROSSHAIR_COLOR_HEX, it)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    app.startForegroundService(serviceIntent)
                } else {
                    app.startService(serviceIntent)
                }
            } catch (_: Exception) {
            }
        }

        val launched = launcherHelper.launchGame(game.packageName)
        if (!launched) {
            startSimulatedGamingSession(game)
        }
    }

    fun updateGameProfilePreset(game: GameItem, preset: GameProfilePreset) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = game.copy(profilePreset = preset.name)
            repository.insertOrUpdateGame(updated)
            if (_selectedGame.value?.packageName == game.packageName) {
                _selectedGame.value = updated
            }
        }
    }

    fun updateGameCustomProfile(
        game: GameItem,
        customHudStyle: String? = game.customHudStyle,
        hudStartMinimized: Boolean = game.hudStartMinimized,
        clearRamOnLaunch: Boolean? = game.clearRamOnLaunch,
        dndOnLaunch: Boolean? = game.dndOnLaunch,
        keepScreenAwake: Boolean? = game.keepScreenAwake
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = game.copy(
                profilePreset = GameProfilePreset.CUSTOM.name,
                customHudStyle = customHudStyle,
                hudStartMinimized = hudStartMinimized,
                clearRamOnLaunch = clearRamOnLaunch,
                dndOnLaunch = dndOnLaunch,
                keepScreenAwake = keepScreenAwake
            )
            repository.insertOrUpdateGame(updated)
            if (_selectedGame.value?.packageName == game.packageName) {
                _selectedGame.value = updated
            }
        }
    }

    fun toggleGameInLauncher(game: GameItem, isInLauncher: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setGameInLauncher(game.packageName, isInLauncher)
        }
    }

    fun toggleGameHud(game: GameItem, isEnabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setGameHudEnabled(game.packageName, isEnabled)
            if (_selectedGame.value?.packageName == game.packageName) {
                _selectedGame.value = _selectedGame.value?.copy(isHudEnabled = isEnabled)
            }
        }
    }

    fun updateGameTags(game: GameItem, newTags: List<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            val formattedTags = newTags
                .flatMap { it.split(",") }
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .joinToString(",")
            val updated = game.copy(tagsCsv = formattedTags)
            repository.insertOrUpdateGame(updated)
            if (_selectedGame.value?.packageName == game.packageName) {
                _selectedGame.value = updated
            }
        }
    }

    // Game Mode Operations
    fun toggleGameMode(enabled: Boolean) {
        val hasDnd = gameModeManager.isNotificationPolicyAccessGranted()
        val updated = _gameModeState.value.copy(
            isGameModeEnabled = enabled,
            hasDndPermission = hasDnd,
            doNotDisturbEnabled = _gameModeState.value.doNotDisturbEnabled && hasDnd
        )
        _gameModeState.value = updated
        saveGameModeStateToPrefs(updated)

        if (enabled) {
            if (updated.clearMemoryEnabled) {
                cleanBackgroundProcesses()
            }
            if (updated.doNotDisturbEnabled && hasDnd) {
                gameModeManager.enableDoNotDisturb()
            }
        } else {
            gameModeManager.restoreDoNotDisturb()
        }
        try {
            PlayVitalsWidgetProvider.updateAllWidgets(getApplication())
        } catch (_: Exception) {
        }
    }

    fun toggleClearMemory(enabled: Boolean) {
        val updated = _gameModeState.value.copy(clearMemoryEnabled = enabled)
        _gameModeState.value = updated
        saveGameModeStateToPrefs(updated)
    }

    fun toggleDoNotDisturb(enabled: Boolean) {
        val hasDnd = gameModeManager.isNotificationPolicyAccessGranted()
        if (enabled && !hasDnd) {
            gameModeManager.openNotificationPolicySettings()
            _gameModeState.value = _gameModeState.value.copy(hasDndPermission = false)
            return
        }
        val updated = _gameModeState.value.copy(
            doNotDisturbEnabled = enabled,
            hasDndPermission = hasDnd
        )
        _gameModeState.value = updated
        saveGameModeStateToPrefs(updated)

        if (updated.isGameModeEnabled) {
            if (enabled) gameModeManager.enableDoNotDisturb()
            else gameModeManager.restoreDoNotDisturb()
        }
    }

    fun toggleKeepScreenAwake(enabled: Boolean) {
        val updated = _gameModeState.value.copy(keepScreenAwakeEnabled = enabled)
        _gameModeState.value = updated
        saveGameModeStateToPrefs(updated)
    }

    suspend fun cleanBackgroundProcessesAndReturn(): OptimizationResult = withContext(Dispatchers.IO) {
        val result = deviceMonitor.optimizeBackgroundProcesses()
        _gameModeState.value = _gameModeState.value.copy(lastOptimizationResult = result)
        val current = deviceMonitor.readCurrentStats(_liveStats.value.networkLatencyMs)
        _liveStats.value = current
        result
    }

    fun cleanBackgroundProcesses() {
        viewModelScope.launch(Dispatchers.IO) {
            cleanBackgroundProcessesAndReturn()
        }
    }

    // HUD Settings
    fun updateHudSettings(updater: (HudSettings) -> HudSettings) {
        val newSettings = updater(_hudSettings.value)
        _hudSettings.value = newSettings
        saveHudSettingsToPrefs(newSettings)
    }

    // GFX Recommendations
    fun computeGfxRecommendations() {
        viewModelScope.launch(Dispatchers.IO) {
            _gfxRecommendation.value = _gfxRecommendation.value.copy(isAnalyzing = true)
            delay(500)

            val app = getApplication<Application>()
            val stats = deviceMonitor.readCurrentStats(_liveStats.value.networkLatencyMs)
            _liveStats.value = stats

            val ramGb = stats.totalRamBytes / (1024.0 * 1024.0 * 1024.0)
            val cores = stats.cpuCores
            val refreshHz = stats.screenRefreshRateHz

            val result = when {
                ramGb >= 7.0 && cores >= 8 -> {
                    GfxRecommendation(
                        graphicsLevel = app.getString(R.string.gfx_quality_ultra),
                        frameRate = app.getString(R.string.gfx_fps_value_fmt, if (refreshHz >= 90) refreshHz else 60),
                        resolutionScale = app.getString(R.string.gfx_scale_native),
                        shadows = app.getString(R.string.gfx_shadows_dynamic),
                        hardwareTier = app.getString(R.string.gfx_tier_flagship),
                        isAnalyzing = false
                    )
                }
                ramGb >= 4.0 && cores >= 6 -> {
                    GfxRecommendation(
                        graphicsLevel = app.getString(R.string.gfx_quality_balanced),
                        frameRate = app.getString(R.string.gfx_fps_value_fmt, 60),
                        resolutionScale = app.getString(R.string.gfx_scale_native),
                        shadows = app.getString(R.string.gfx_shadows_soft),
                        hardwareTier = app.getString(R.string.gfx_tier_mid_high),
                        isAnalyzing = false
                    )
                }
                else -> {
                    GfxRecommendation(
                        graphicsLevel = app.getString(R.string.gfx_quality_smooth),
                        frameRate = app.getString(R.string.gfx_fps_value_fmt, 30),
                        resolutionScale = app.getString(R.string.gfx_scale_lower),
                        shadows = app.getString(R.string.gfx_shadows_off),
                        hardwareTier = app.getString(R.string.gfx_tier_standard),
                        isAnalyzing = false
                    )
                }
            }
            _gfxRecommendation.value = result
        }
    }

    // In-App Active Gaming Session fallback
    private fun startSimulatedGamingSession(game: GameItem) {
        simSessionJob?.cancel()
        sessionSimStartTime = System.currentTimeMillis()
        simPingSamples.clear()
        simMinRam = _liveStats.value.freeRamPercent.coerceAtLeast(1)
        simPeakTemp = _liveStats.value.batteryTempC
        _isSimulatedGamingSession.value = true
        _simulatedElapsedSeconds.value = 0L

        simSessionJob = viewModelScope.launch {
            while (isActive && _isSimulatedGamingSession.value) {
                delay(1000)
                _simulatedElapsedSeconds.value = (System.currentTimeMillis() - sessionSimStartTime) / 1000
            }
        }
    }

    fun finishSimulatedGamingSession() {
        if (!_isSimulatedGamingSession.value) return
        val game = _selectedGame.value ?: return
        simSessionJob?.cancel()
        _isSimulatedGamingSession.value = false
        val durationSafe = (System.currentTimeMillis() - sessionSimStartTime).coerceAtLeast(1000L)

        val pingSnapshot = simPingSamples.toList()
        val avgLatency = if (pingSnapshot.isNotEmpty()) {
            pingSnapshot.average().roundToInt()
        } else {
            _liveStats.value.networkLatencyMs
        }
        val jitter = if (pingSnapshot.size >= 2) {
            pingSnapshot.zipWithNext { a, b -> abs(b - a) }.average().roundToInt()
        } else {
            0
        }
        val app = getApplication<Application>()
        val minRam = simMinRam.coerceAtMost(_liveStats.value.freeRamPercent)
        val peakTemp = maxOf(simPeakTemp, _liveStats.value.batteryTempC)

        val pingScore = if (avgLatency <= 0) 0 else (100 - (avgLatency - 20) * 0.45 - jitter * 0.5).roundToInt().coerceIn(20, 100)
        val memScore = (minRam * 1.8).roundToInt().coerceIn(25, 100)
        val tempScore = if (peakTemp <= 0f) 0 else (100 - (peakTemp - 25) * 4).roundToInt().coerceIn(20, 100)
        val overall = buildList {
            add(memScore)
            if (pingScore > 0) add(pingScore)
            if (tempScore > 0) add(tempScore)
        }.average().roundToInt()

        val summary = buildString {
            when {
                minRam >= 40 -> append(app.getString(R.string.session_mem_comfortable))
                minRam >= 25 -> append(app.getString(R.string.session_mem_moderate))
                else -> append(app.getString(R.string.session_mem_tight))
            }
            append(" ")
            when {
                peakTemp <= 0f -> append(app.getString(R.string.session_temp_na))
                peakTemp <= 35f -> append(app.getString(R.string.session_temp_cool))
                else -> append(app.getString(R.string.session_temp_warm))
            }
        }

        val session = GameSession(
            packageName = game.packageName,
            gameTitle = game.displayName,
            startTime = sessionSimStartTime,
            durationMillis = durationSafe,
            avgLatencyMs = avgLatency,
            pingJitterMs = jitter,
            minFreeRamPercent = minRam,
            peakBatteryTempC = peakTemp,
            overallScore = overall,
            pingScore = pingScore,
            memoryScore = memScore,
            tempScore = tempScore,
            summaryText = summary
        )

        viewModelScope.launch(Dispatchers.IO) {
            val id = repository.saveSession(session)
            val savedSession = session.copy(id = id)
            withContext(Dispatchers.Main) {
                recordSessionCompleteAction()
                openSessionReport(savedSession)
            }
        }
    }

    // Reflex Trainer: Reaction Speed Drill
    fun setReflexDrillType(type: ReflexDrillType) {
        if (_reflexDrillType.value != type) {
            _reflexDrillType.value = type
            resetReflexDrills()
        }
    }

    fun toggleReflexHaptics(enabled: Boolean) {
        _isReflexHapticsEnabled.value = enabled
        getApplication<Application>().getSharedPreferences("reflex_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("haptics_enabled", enabled)
            .apply()
    }

    fun toggleReflexAudio(enabled: Boolean) {
        _isReflexAudioEnabled.value = enabled
        getApplication<Application>().getSharedPreferences("reflex_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("audio_cues_enabled", enabled)
            .apply()
        if (enabled) {
            reflexAudioFeedback.playHitCue(true)
        }
    }

    private fun loadDailyWarmupState() {
        val prefs = getApplication<Application>().getSharedPreferences("reflex_prefs", Context.MODE_PRIVATE)
        val today = DailyWarmupEvaluator.localDayKey()
        val stored = DailyWarmupState(
            dayKey = prefs.getLong("warmup_day_key", 0L),
            reactionDone = prefs.getBoolean("warmup_reaction_done", false),
            reactionBestTodayMs = prefs.getLong("warmup_reaction_ms", 0L).takeIf { it > 0L },
            blitzDone = prefs.getBoolean("warmup_blitz_done", false),
            blitzBestTodayMs = prefs.getLong("warmup_blitz_ms", 0L).takeIf { it > 0L },
            gridshotDone = prefs.getBoolean("warmup_gridshot_done", false),
            gridshotBestTodayMs = prefs.getLong("warmup_gridshot_ms", 0L).takeIf { it > 0L },
            currentStreakDays = prefs.getInt("warmup_streak_days", 0),
            bestStreakDays = prefs.getInt("warmup_best_streak_days", 0),
            lastCompletedDayKey = prefs.getLong("warmup_last_completed_day", 0L),
            isGuidedModeActive = false
        )
        val normalized = DailyWarmupEvaluator.normalizeForDay(stored, today)
        _dailyWarmupState.value = normalized
        if (normalized != stored) {
            persistDailyWarmupState(normalized)
        }
    }

    private fun persistDailyWarmupState(state: DailyWarmupState) {
        val prefs = getApplication<Application>().getSharedPreferences("reflex_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putLong("warmup_day_key", state.dayKey)
            .putBoolean("warmup_reaction_done", state.reactionDone)
            .putLong("warmup_reaction_ms", state.reactionBestTodayMs ?: 0L)
            .putBoolean("warmup_blitz_done", state.blitzDone)
            .putLong("warmup_blitz_ms", state.blitzBestTodayMs ?: 0L)
            .putBoolean("warmup_gridshot_done", state.gridshotDone)
            .putLong("warmup_gridshot_ms", state.gridshotBestTodayMs ?: 0L)
            .putInt("warmup_streak_days", state.currentStreakDays)
            .putInt("warmup_best_streak_days", state.bestStreakDays)
            .putLong("warmup_last_completed_day", state.lastCompletedDayKey)
            .apply()
        try {
            PlayVitalsWidgetProvider.updateAllWidgets(getApplication())
        } catch (_: Exception) {
        }
    }

    private fun recordWarmupDrillCompletion(drillType: ReflexDrillType, scoreMs: Long) {
        val today = DailyWarmupEvaluator.localDayKey()
        val updated = DailyWarmupEvaluator.recordDrillCompletion(
            current = _dailyWarmupState.value,
            drillType = drillType,
            scoreMs = scoreMs,
            todayDayKey = today
        )
        _dailyWarmupState.value = updated
        persistDailyWarmupState(updated)
    }

    fun startOrAdvanceGuidedWarmup(drillType: ReflexDrillType) {
        val normalized = DailyWarmupEvaluator.normalizeForDay(
            _dailyWarmupState.value,
            DailyWarmupEvaluator.localDayKey()
        )
        _dailyWarmupState.value = normalized.copy(isGuidedModeActive = true)
        setReflexDrillType(drillType)
    }

    fun exitGuidedWarmup() {
        _dailyWarmupState.value = _dailyWarmupState.value.copy(isGuidedModeActive = false)
    }

    fun resetReflexDrills() {
        reactionJob?.cancel()
        blitzTimerJob?.cancel()
        gridshotTimerJob?.cancel()
        trackingTimerJob?.cancel()
        trackingPointerDown = false
        _reactionState.value = ReactionState.IDLE
        _reactionTimeResultMs.value = null
        _isNewPersonalBest.value = false
        _isBlitzActive.value = false
        _blitzFinalScore.value = null
        _blitzRemainingCount.value = 12
        _blitzTimeElapsedMs.value = 0L
        _blitzTargets.value = emptyList()
        _gridshotState.value = GridshotState()
        _trackingState.value = TrackingDrillState()
    }

    fun startReactionDrill() {
        reactionJob?.cancel()
        _reactionState.value = ReactionState.WAITING_FOR_GREEN
        _reactionTimeResultMs.value = null
        _isNewPersonalBest.value = false

        reactionJob = viewModelScope.launch {
            val delayMs = Random.nextLong(1700, 4400)
            delay(delayMs)
            if (isActive && _reactionState.value == ReactionState.WAITING_FOR_GREEN) {
                reactionStartTimeNano = SystemClock.elapsedRealtimeNanos()
                _reactionState.value = ReactionState.READY_TAP_NOW
                reflexAudioFeedback.playGoCue(_isReflexAudioEnabled.value)
            }
        }
    }

    fun handleReactionTap() {
        when (_reactionState.value) {
            ReactionState.WAITING_FOR_GREEN -> {
                reactionJob?.cancel()
                _reactionState.value = ReactionState.EARLY_TAP
                reflexAudioFeedback.playMissCue(_isReflexAudioEnabled.value)
            }
            ReactionState.READY_TAP_NOW -> {
                val endNanos = SystemClock.elapsedRealtimeNanos()
                val elapsedMs = ((endNanos - reactionStartTimeNano) / 1_000_000L).coerceAtLeast(1L)
                val previousBest = bestReactionScore.value
                _isNewPersonalBest.value = previousBest == null || elapsedMs < previousBest
                _reactionTimeResultMs.value = elapsedMs
                _reactionState.value = ReactionState.RESULT
                reflexAudioFeedback.playHitCue(_isReflexAudioEnabled.value)

                val rank = when {
                    elapsedMs < 200 -> "GODLIKE"
                    elapsedMs < 250 -> "PRO"
                    elapsedMs < 320 -> "SOLID"
                    else -> "CASUAL"
                }

                recordWarmupDrillCompletion(ReflexDrillType.REACTION_SPEED, elapsedMs)
                viewModelScope.launch(Dispatchers.IO) {
                    repository.saveReflexScore(
                        ReflexScore(
                            drillType = "REACTION_SPEED",
                            scoreValueMs = elapsedMs,
                            rankBadge = rank
                        )
                    )
                }
            }
            ReactionState.EARLY_TAP, ReactionState.RESULT, ReactionState.IDLE -> {
                startReactionDrill()
            }
        }
    }

    // Reflex Trainer: Target Blitz Drill (12 Targets)
    fun startTargetBlitzDrill() {
        blitzTimerJob?.cancel()
        _blitzRemainingCount.value = 12
        _blitzTimeElapsedMs.value = 0L
        _blitzFinalScore.value = null
        _isNewPersonalBest.value = false
        _isBlitzActive.value = true

        spawnNextTarget()

        blitzStartTimeRealtime = SystemClock.elapsedRealtime()
        blitzTimerJob = viewModelScope.launch {
            while (isActive && _isBlitzActive.value && _blitzRemainingCount.value > 0) {
                delay(16)
                _blitzTimeElapsedMs.value = SystemClock.elapsedRealtime() - blitzStartTimeRealtime
            }
        }
    }

    private fun spawnNextTarget() {
        var nextX = Random.nextFloat() * 0.72f + 0.14f
        var nextY = Random.nextFloat() * 0.68f + 0.16f
        // Ensure new target is meaningfully separated from the previous target
        var attempts = 0
        while (hypot((nextX - lastTargetX).toDouble(), (nextY - lastTargetY).toDouble()) < 0.25 && attempts < 10) {
            nextX = Random.nextFloat() * 0.72f + 0.14f
            nextY = Random.nextFloat() * 0.68f + 0.16f
            attempts++
        }
        lastTargetX = nextX
        lastTargetY = nextY
        _blitzTargets.value = listOf(
            TargetPosition(id = 12 - _blitzRemainingCount.value + 1, xPercent = nextX, yPercent = nextY)
        )
    }

    fun hitBlitzTarget() {
        if (!_isBlitzActive.value) return
        val currentRemaining = _blitzRemainingCount.value - 1
        _blitzRemainingCount.value = currentRemaining

        if (currentRemaining <= 0) {
            blitzTimerJob?.cancel()
            _isBlitzActive.value = false
            val totalTime = (SystemClock.elapsedRealtime() - blitzStartTimeRealtime).coerceAtLeast(1L)
            val previousBest = bestBlitzScore.value
            _isNewPersonalBest.value = previousBest == null || totalTime < previousBest
            _blitzTimeElapsedMs.value = totalTime
            _blitzFinalScore.value = totalTime
            _blitzTargets.value = emptyList()
            reflexAudioFeedback.playCompleteCue(_isReflexAudioEnabled.value)

            recordWarmupDrillCompletion(ReflexDrillType.TARGET_BLITZ, totalTime)
            viewModelScope.launch(Dispatchers.IO) {
                repository.saveReflexScore(
                    ReflexScore(
                        drillType = "TARGET_BLITZ",
                        scoreValueMs = totalTime,
                        rankBadge = when {
                            totalTime < 4500 -> "LEGENDARY"
                            totalTime < 7000 -> "PRO"
                            else -> "SOLID"
                        }
                    )
                )
            }
        } else {
            reflexAudioFeedback.playHitCue(_isReflexAudioEnabled.value)
            spawnNextTarget()
        }
    }

    // Reflex Trainer: Gridshot Precision 3x3 Drill (30s sprint, 3 simultaneous targets)
    fun startGridshotDrill() {
        gridshotTimerJob?.cancel()
        _isNewPersonalBest.value = false
        val initialTargets = (0 until 9).shuffled().take(3).toSet()
        _gridshotState.value = GridshotState(
            isActive = true,
            activeCells = initialTargets,
            hits = 0,
            misses = 0,
            timeRemainingMs = GRIDSHOT_DURATION_MS,
            lastResultMsPerHit = null,
            lastAccuracyPercent = null,
            lastTotalHits = null,
            lastMissCell = null,
            lastHitCell = null
        )
        gridshotStartTimeRealtime = SystemClock.elapsedRealtime()
        gridshotTimerJob = viewModelScope.launch {
            while (isActive && _gridshotState.value.isActive) {
                delay(25)
                val elapsed = SystemClock.elapsedRealtime() - gridshotStartTimeRealtime
                val remaining = (GRIDSHOT_DURATION_MS - elapsed).coerceAtLeast(0L)
                if (remaining <= 0L) {
                    finishGridshotDrill()
                    break
                } else {
                    _gridshotState.value = _gridshotState.value.copy(timeRemainingMs = remaining)
                }
            }
        }
    }

    fun tapGridshotCell(cellIndex: Int): Boolean {
        val current = _gridshotState.value
        if (!current.isActive || cellIndex !in 0 until 9) return false

        return if (cellIndex in current.activeCells) {
            val remainingActive = current.activeCells - cellIndex
            val availablePool = (0 until 9).filter { it !in remainingActive && it != cellIndex }
            val nextCell = availablePool.randomOrNull() ?: cellIndex
            _gridshotState.value = current.copy(
                activeCells = remainingActive + nextCell,
                hits = current.hits + 1,
                lastHitCell = cellIndex,
                lastMissCell = null
            )
            reflexAudioFeedback.playHitCue(_isReflexAudioEnabled.value)
            true
        } else {
            _gridshotState.value = current.copy(
                misses = current.misses + 1,
                lastMissCell = cellIndex
            )
            reflexAudioFeedback.playMissCue(_isReflexAudioEnabled.value)
            false
        }
    }

    private fun finishGridshotDrill() {
        gridshotTimerJob?.cancel()
        val current = _gridshotState.value
        if (!current.isActive) return
        val totalHits = current.hits
        val totalAttempts = (current.hits + current.misses).coerceAtLeast(1)
        val accuracy = (totalHits * 100f / totalAttempts).coerceIn(0f, 100f)
        val msPerHit = if (totalHits > 0) {
            (GRIDSHOT_DURATION_MS / totalHits).coerceAtLeast(50L)
        } else {
            GRIDSHOT_DURATION_MS
        }

        val previousBest = bestGridshotScore.value
        val isPb = totalHits > 0 && (previousBest == null || msPerHit < previousBest)
        _isNewPersonalBest.value = isPb

        _gridshotState.value = current.copy(
            isActive = false,
            activeCells = emptySet(),
            timeRemainingMs = 0L,
            lastResultMsPerHit = msPerHit,
            lastAccuracyPercent = accuracy,
            lastTotalHits = totalHits,
            lastMissCell = null
        )

        if (totalHits > 0) {
            val rank = when {
                totalHits >= 60 && accuracy >= 90f -> "GODLIKE"
                totalHits >= 45 && accuracy >= 80f -> "PRO"
                totalHits >= 30 -> "SOLID"
                else -> "CASUAL"
            }
            reflexAudioFeedback.playCompleteCue(_isReflexAudioEnabled.value)
            recordWarmupDrillCompletion(ReflexDrillType.GRIDSHOT_PRECISION, msPerHit)
            viewModelScope.launch(Dispatchers.IO) {
                repository.saveReflexScore(
                    ReflexScore(
                        drillType = "GRIDSHOT_PRECISION",
                        scoreValueMs = msPerHit,
                        accuracyPercent = accuracy,
                        rankBadge = rank
                    )
                )
            }
        }
    }

    // Reflex Trainer: Moving Target Tracking Drill (20s continuous follow)
    fun startTrackingDrill() {
        trackingTimerJob?.cancel()
        _isNewPersonalBest.value = false
        trackingPointerDown = false
        val phaseOffset = Random.nextDouble(0.0, 6.28318)
        val (initX, initY) = TrackingTargetEngine.computeTargetPosition(0L, phaseOffset)
        _trackingState.value = TrackingDrillState(
            isActive = true,
            targetX = initX,
            targetY = initY,
            timeRemainingMs = TrackingTargetEngine.DRILL_DURATION_MS
        )
        trackingStartTimeRealtime = SystemClock.elapsedRealtime()
        reflexAudioFeedback.playGoCue(_isReflexAudioEnabled.value)

        trackingTimerJob = viewModelScope.launch {
            val tickMs = 33L
            var wasOnTarget = false
            while (isActive && _trackingState.value.isActive) {
                delay(tickMs)
                val elapsed = SystemClock.elapsedRealtime() - trackingStartTimeRealtime
                val remaining = (TrackingTargetEngine.DRILL_DURATION_MS - elapsed).coerceAtLeast(0L)
                if (remaining <= 0L) {
                    finishTrackingDrill()
                    break
                }
                val (tx, ty) = TrackingTargetEngine.computeTargetPosition(elapsed, phaseOffset)
                val onTarget = trackingPointerDown && TrackingTargetEngine.isPointOnTarget(
                    pointerXNorm = trackingPointerX,
                    pointerYNorm = trackingPointerY,
                    targetXNorm = tx,
                    targetYNorm = ty
                )
                if (onTarget && !wasOnTarget) {
                    reflexAudioFeedback.playHitCue(_isReflexAudioEnabled.value)
                }
                wasOnTarget = onTarget

                val cur = _trackingState.value
                val nextStreak = if (onTarget) cur.currentHoldStreakMs + tickMs else 0L
                val bestStreak = maxOf(cur.bestHoldStreakMs, nextStreak)
                _trackingState.value = cur.copy(
                    targetX = tx,
                    targetY = ty,
                    isPointerActive = trackingPointerDown,
                    isOnTarget = onTarget,
                    onTargetTicks = cur.onTargetTicks + if (onTarget) 1 else 0,
                    totalTicks = cur.totalTicks + 1,
                    currentHoldStreakMs = nextStreak,
                    bestHoldStreakMs = bestStreak,
                    timeRemainingMs = remaining
                )
            }
        }
    }

    fun updateTrackingPointer(isDown: Boolean, normX: Float, normY: Float) {
        trackingPointerDown = isDown
        trackingPointerX = normX.coerceIn(0f, 1f)
        trackingPointerY = normY.coerceIn(0f, 1f)
    }

    private fun finishTrackingDrill() {
        trackingTimerJob?.cancel()
        val cur = _trackingState.value
        if (!cur.isActive) return
        val acc = cur.liveAccuracyPercent
        val prevBest = bestTrackingAccuracyPercent.value
        _isNewPersonalBest.value = cur.totalTicks > 0 && (prevBest == null || acc > prevBest)
        val rank = when {
            acc >= 85 -> "GODLIKE"
            acc >= 70 -> "PRO"
            acc >= 50 -> "SOLID"
            else -> "CASUAL"
        }
        reflexAudioFeedback.playCompleteCue(_isReflexAudioEnabled.value)
        _trackingState.value = cur.copy(
            isActive = false,
            isPointerActive = false,
            isOnTarget = false,
            timeRemainingMs = 0L,
            lastAccuracyPercent = acc,
            lastBestStreakMs = cur.bestHoldStreakMs,
            lastRankBadge = rank
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveReflexScore(
                ReflexScore(
                    drillType = "TARGET_TRACKING",
                    scoreValueMs = cur.bestHoldStreakMs.coerceAtLeast(100L),
                    accuracyPercent = acc.toFloat(),
                    rankBadge = rank
                )
            )
        }
    }

    fun deleteReflexScore(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteReflexScore(id)
        }
    }

    fun clearReflexHistory(drillType: ReflexDrillType) {
        val key = when (drillType) {
            ReflexDrillType.REACTION_SPEED -> "REACTION_SPEED"
            ReflexDrillType.TARGET_BLITZ -> "TARGET_BLITZ"
            ReflexDrillType.GRIDSHOT_PRECISION -> "GRIDSHOT_PRECISION"
            ReflexDrillType.TARGET_TRACKING -> "TARGET_TRACKING"
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearReflexScores(key)
        }
    }

    override fun onCleared() {
        super.onCleared()
        framePacingMonitor?.stop()
        framePacingMonitor = null
        reflexAudioFeedback.release()
    }

    companion object {
        const val GRIDSHOT_DURATION_MS = 30_000L
    }
}
