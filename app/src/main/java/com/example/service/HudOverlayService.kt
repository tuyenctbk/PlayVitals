package com.example.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.ServiceCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import android.content.SharedPreferences
import com.example.data.db.GameDatabase
import com.example.data.model.CrosshairColorPreset
import com.example.data.model.CrosshairStyle
import com.example.data.model.GameProfilePreset
import com.example.data.model.GameSession
import com.example.data.model.HudSettings
import com.example.data.model.HudVisualStyle
import com.example.data.model.ThemeMode
import com.example.data.repository.GameRepository
import com.example.system.BreakReminderHelper
import com.example.system.DeviceMonitor
import com.example.system.GameCrosshairOverride
import com.example.system.GameCrosshairOverrides
import com.example.system.GameModeManager
import com.example.ui.components.CrosshairReticle
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.TelemetryMonoFontFamily
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.*
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class HudOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var crosshairView: View? = null
    private var serviceLifecycleOwner: ServiceLifecycleOwner? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var pollingJob: Job? = null

    private var deviceMonitor: DeviceMonitor? = null
    private var gameRepository: GameRepository? = null
    private var gameModeManager: GameModeManager? = null
    private var overlayLayoutParams: WindowManager.LayoutParams? = null
    private val hudPrefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key != null && (
                key.startsWith("crosshair_") ||
                    key == "bg_opacity" ||
                    key == "text_size_scale" ||
                    key == "visual_style" ||
                    key == "live_hud_alerts_enabled" ||
                    key == "break_reminder_minutes" ||
                    key == "show_fps_meter" ||
                    key == "show_free_ram" ||
                    key == "show_latency" ||
                    key == "show_refresh_rate" ||
                    key == "show_battery_temp" ||
                    key == "show_battery_level" ||
                    key == "warn_low_ram" ||
                    key == "warn_high_temp" ||
                    key == "warn_high_ping" ||
                    key == "auto_refresh_limiter"
                )
        ) {
            serviceScope.launch {
                loadSavedHudSettings()
                _currentHudSettings.value = resolveActiveHudSettings(_currentHudSettings.value)
                updateCrosshairWindow()
            }
        }
    }

    // Active session tracking state
    private var activeGamePackage: String = ""
    private val _activeGameTitle = mutableStateOf("")
    private val _activeProfilePreset = mutableStateOf(GameProfilePreset.GLOBAL_DEFAULT)
    private var sessionStartTime: Long = 0L
    private var perGameKeepScreenAwake: Boolean? = null
    private var restoreDndOnDestroy: Boolean = false
    private var activeCrosshairOverride: GameCrosshairOverride? = null
    private var activeStyleOverride: HudVisualStyle? = null
    private var activeOpacityOverride: Float? = null
    private var activeEcoOverride: Boolean? = null

    private var framePacingMonitor: com.example.system.FramePacingMonitor? = null
    private val _framePacingSnapshot = mutableStateOf(com.example.system.FramePacingSnapshot())
    private val sessionFpsSamples = ArrayDeque<Int>()
    private val sessionJankSamples = ArrayDeque<Int>()

    private val _freeRamPercent = mutableStateOf(0)
    private val _freeRamGb = mutableStateOf("--")
    private val _latencyMs = mutableStateOf(0)
    private val _refreshRateHz = mutableStateOf(0)
    private val _batteryTempC = mutableStateOf(0f)
    private val _elapsedSeconds = mutableStateOf(0L)
    private val _minRamPercent = mutableStateOf(100)
    private val _peakTempC = mutableStateOf(0f)
    private val _isMinimized = mutableStateOf(false)
    private val _isLocked = mutableStateOf(false)
    private val _batteryLevel = mutableStateOf(0)
    private val _isEcoLimiterActive = mutableStateOf(false)
    private val _currentHudSettings = mutableStateOf(HudSettings())
    private val _isQuickControlsExpanded = mutableStateOf(false)
    private val _isQuickDndActive = mutableStateOf(false)
    private val _quickBoostStatus = mutableStateOf<String?>(null)
    private var quickBoostJob: Job? = null

    private val sessionPingSamples = ArrayDeque<Int>()
    private var hasRecordedRamSample = false
    private var isFinishingSession = false

    private fun appendBoundedSample(buffer: ArrayDeque<Int>, value: Int) {
        if (buffer.size >= MAX_SESSION_SAMPLES) {
            buffer.removeFirst()
        }
        buffer.addLast(value)
    }

    private fun resolveActiveHudSettings(base: HudSettings): HudSettings {
        val withProfile = base.copy(
            visualStyle = activeStyleOverride ?: base.visualStyle,
            backgroundOpacity = activeOpacityOverride ?: base.backgroundOpacity,
            isAutoRefreshRateLimiterEnabled = activeEcoOverride ?: base.isAutoRefreshRateLimiterEnabled
        )
        return GameCrosshairOverrides.resolve(withProfile, activeCrosshairOverride)
    }

    override fun onCreate() {
        super.onCreate()
        deviceMonitor = DeviceMonitor(this)
        gameRepository = GameRepository(GameDatabase.getInstance(this).gameDao())
        gameModeManager = GameModeManager(this)
        getSharedPreferences("hud_prefs", Context.MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(hudPrefsListener)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_STOP_HUD) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (action == ACTION_TOGGLE_LOCK) {
            setHudLocked(!_isLocked.value)
            return START_NOT_STICKY
        }

        activeGamePackage = intent?.getStringExtra(EXTRA_GAME_PACKAGE) ?: ""
        _activeGameTitle.value = intent?.getStringExtra(EXTRA_GAME_TITLE) ?: getString(R.string.active_game_default)
        _activeProfilePreset.value = GameProfilePreset.fromName(intent?.getStringExtra(EXTRA_PROFILE_PRESET))
        _freeRamGb.value = getString(R.string.val_unavailable)
        sessionStartTime = System.currentTimeMillis()
        _minRamPercent.value = 100
        _peakTempC.value = 0f
        _elapsedSeconds.value = 0L
        hasRecordedRamSample = false
        isFinishingSession = false
        sessionPingSamples.clear()
        sessionFpsSamples.clear()
        sessionJankSamples.clear()

        loadSavedHudSettings()
        applyPerGameProfileExtras(intent)

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
        )
        if (!Settings.canDrawOverlays(this)) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        showOverlayWindow()
        updateCrosshairWindow()
        startStatsPolling()
        startFramePacingMonitor()

        return START_NOT_STICKY
    }

    private fun startFramePacingMonitor() {
        framePacingMonitor?.stop()
        framePacingMonitor = com.example.system.FramePacingMonitor(
            targetRefreshHzProvider = { _refreshRateHz.value.takeIf { it > 0 } ?: 60 },
            onSnapshotUpdated = { snapshot ->
                _framePacingSnapshot.value = snapshot
                if (snapshot.fps > 0) {
                    appendBoundedSample(sessionFpsSamples, snapshot.fps)
                    appendBoundedSample(sessionJankSamples, snapshot.jankPercent)
                }
            }
        )
        framePacingMonitor?.start()
    }

    private fun applyPerGameProfileExtras(intent: Intent?) {
        if (intent == null) return
        val base = _currentHudSettings.value
        activeStyleOverride = intent.getStringExtra(EXTRA_HUD_STYLE)?.let { name ->
            HudVisualStyle.entries.firstOrNull { it.name == name }
        }
        activeOpacityOverride = if (intent.hasExtra(EXTRA_HUD_OPACITY)) {
            intent.getFloatExtra(EXTRA_HUD_OPACITY, base.backgroundOpacity).coerceIn(0.2f, 1.0f)
        } else {
            null
        }
        activeEcoOverride = if (intent.hasExtra(EXTRA_HUD_ECO_LIMITER)) {
            intent.getBooleanExtra(EXTRA_HUD_ECO_LIMITER, base.isAutoRefreshRateLimiterEnabled)
        } else {
            null
        }
        val crosshairEnabledOverride = if (intent.hasExtra(EXTRA_CROSSHAIR_ENABLED)) {
            intent.getBooleanExtra(EXTRA_CROSSHAIR_ENABLED, base.isCrosshairEnabled)
        } else {
            null
        }
        val crosshairStyleOverride = intent.getStringExtra(EXTRA_CROSSHAIR_STYLE)?.let { name ->
            CrosshairStyle.entries.firstOrNull { it.name == name }
        }
        val crosshairColorOverride = if (intent.hasExtra(EXTRA_CROSSHAIR_COLOR_HEX)) {
            intent.getLongExtra(EXTRA_CROSSHAIR_COLOR_HEX, base.crosshairColorHex).takeIf { it != 0L }
        } else {
            null
        }
        activeCrosshairOverride = GameCrosshairOverride(
            enabled = crosshairEnabledOverride,
            style = crosshairStyleOverride,
            colorHex = crosshairColorOverride
        ).takeIf { it.hasAnyOverride }

        _currentHudSettings.value = resolveActiveHudSettings(base)
        _isMinimized.value = intent.getBooleanExtra(EXTRA_HUD_START_MINIMIZED, false)
        perGameKeepScreenAwake = if (intent.hasExtra(EXTRA_KEEP_SCREEN_AWAKE)) {
            intent.getBooleanExtra(EXTRA_KEEP_SCREEN_AWAKE, false)
        } else {
            null
        }
        restoreDndOnDestroy = intent.getBooleanExtra(EXTRA_RESTORE_DND_ON_STOP, false)
        _isQuickDndActive.value = restoreDndOnDestroy
        _isQuickControlsExpanded.value = false
        _quickBoostStatus.value = null
    }

    private fun loadSavedHudSettings() {
        val prefs = getSharedPreferences("hud_prefs", Context.MODE_PRIVATE)
        val styleName = prefs.getString("visual_style", HudVisualStyle.CYBERPUNK_NEON.name)
        val style = HudVisualStyle.entries.firstOrNull { it.name == styleName } ?: HudVisualStyle.CYBERPUNK_NEON
        val themeName = prefs.getString("theme_mode", ThemeMode.SYSTEM.name)
        val theme = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM

        val crosshairStyleName = prefs.getString("crosshair_style", CrosshairStyle.CROSS.name)
        val crosshairStyle = CrosshairStyle.entries.firstOrNull { it.name == crosshairStyleName } ?: CrosshairStyle.CROSS

        _isLocked.value = prefs.getBoolean("hud_locked", false)
        _currentHudSettings.value = HudSettings(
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

    private fun setHudLocked(locked: Boolean) {
        _isLocked.value = locked
        getSharedPreferences("hud_prefs", Context.MODE_PRIVATE).edit()
            .putBoolean("hud_locked", locked)
            .apply()
        val manager = getSystemService(NotificationManager::class.java)
        try {
            manager?.notify(NOTIFICATION_ID, buildNotification())
        } catch (_: Exception) {
        }
    }

    private fun triggerQuickRamBoost() {
        quickBoostJob?.cancel()
        quickBoostJob = serviceScope.launch {
            val result = withContext(Dispatchers.IO) {
                deviceMonitor?.optimizeBackgroundProcesses()
            }
            val refreshed = withContext(Dispatchers.IO) {
                deviceMonitor?.readCurrentStats(_latencyMs.value)
            }
            if (refreshed != null) {
                _freeRamPercent.value = refreshed.freeRamPercent
                val freeGb = refreshed.freeRamBytes / (1024.0 * 1024.0 * 1024.0)
                if (refreshed.totalRamBytes > 0) {
                    _freeRamGb.value = getString(R.string.unit_gb_fmt, String.format(Locale.getDefault(), "%.1f", freeGb))
                }
            }
            _quickBoostStatus.value = result?.message ?: getString(R.string.opt_cache_trimmed)
            delay(2600L)
            _quickBoostStatus.value = null
        }
    }

    private fun toggleQuickCrosshair() {
        val next = !_currentHudSettings.value.isCrosshairEnabled
        if (activeCrosshairOverride != null) {
            activeCrosshairOverride = activeCrosshairOverride?.copy(enabled = next)
        } else {
            getSharedPreferences("hud_prefs", Context.MODE_PRIVATE).edit()
                .putBoolean("crosshair_enabled", next)
                .apply()
        }
        _currentHudSettings.value = _currentHudSettings.value.copy(isCrosshairEnabled = next)
        updateCrosshairWindow()
    }

    private fun toggleQuickAlerts() {
        val next = !_currentHudSettings.value.isLiveHudAlertsEnabled
        getSharedPreferences("hud_prefs", Context.MODE_PRIVATE).edit()
            .putBoolean("live_hud_alerts_enabled", next)
            .apply()
        _currentHudSettings.value = _currentHudSettings.value.copy(isLiveHudAlertsEnabled = next)
    }

    private fun cycleQuickOpacity() {
        val cur = _currentHudSettings.value.backgroundOpacity
        val next = when {
            cur >= 0.90f -> 0.65f
            cur >= 0.60f -> 0.45f
            else -> 0.92f
        }
        getSharedPreferences("hud_prefs", Context.MODE_PRIVATE).edit()
            .putFloat("bg_opacity", next)
            .apply()
        _currentHudSettings.value = _currentHudSettings.value.copy(backgroundOpacity = next)
    }

    private fun toggleQuickDnd() {
        val gm = gameModeManager ?: return
        if (!gm.isNotificationPolicyAccessGranted()) {
            gm.openNotificationPolicySettings()
            return
        }
        if (_isQuickDndActive.value) {
            gm.restoreDoNotDisturb()
            _isQuickDndActive.value = false
            restoreDndOnDestroy = false
        } else if (gm.enableDoNotDisturb()) {
            _isQuickDndActive.value = true
            restoreDndOnDestroy = true
        }
    }

    private fun shouldKeepScreenAwake(): Boolean {
        perGameKeepScreenAwake?.let { return it }
        val prefs = getSharedPreferences("game_mode_prefs", Context.MODE_PRIVATE)
        val isGameModeOn = prefs.getBoolean("is_game_mode_enabled", false)
        val keepAwake = prefs.getBoolean("keep_screen_awake", true)
        return isGameModeOn && keepAwake
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.hud_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.hud_channel_desc)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, HudOverlayService::class.java).apply {
            action = ACTION_STOP_HUD
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val lockIntent = Intent(this, HudOverlayService::class.java).apply {
            action = ACTION_TOGGLE_LOCK
        }
        val lockPendingIntent = PendingIntent.getService(
            this, 2, lockIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val mainIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val mainPendingIntent = PendingIntent.getActivity(
            this, 1, mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val lockLabel = getString(
            if (_isLocked.value) R.string.hud_notif_unlock_action else R.string.hud_notif_lock_action
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.hud_notif_title_fmt, _activeGameTitle.value))
            .setContentText(getString(R.string.hud_notif_text))
            .setSmallIcon(R.drawable.ic_hud_notification)
            .setContentIntent(mainPendingIntent)
            .addAction(android.R.drawable.ic_lock_lock, lockLabel, lockPendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, getString(R.string.hud_stop_action), stopPendingIntent)
            .setOngoing(true)
            .build()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showOverlayWindow() {
        if (!Settings.canDrawOverlays(this)) {
            return
        }

        if (overlayView != null) {
            overlayLayoutParams?.let { params ->
                var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                if (shouldKeepScreenAwake()) {
                    flags = flags or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                }
                params.flags = flags
                try {
                    windowManager?.updateViewLayout(overlayView, params)
                } catch (_: Exception) {
                }
            }
            return
        }

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val savedX = getSharedPreferences("hud_prefs", Context.MODE_PRIVATE).getInt("hud_x", 40)
        val savedY = getSharedPreferences("hud_prefs", Context.MODE_PRIVATE).getInt("hud_y", 120)

        var windowFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        if (shouldKeepScreenAwake()) {
            windowFlags = windowFlags or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        }

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            windowFlags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = savedX.coerceAtLeast(0)
            y = savedY.coerceAtLeast(0)
        }
        overlayLayoutParams = layoutParams

        val owner = ServiceLifecycleOwner().apply { onCreate() }
        serviceLifecycleOwner = owner

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent {
                HudOverlayContent(
                    gameTitle = _activeGameTitle.value,
                    freeRamPercent = _freeRamPercent.value,
                    freeRamGb = _freeRamGb.value,
                    latencyMs = _latencyMs.value,
                    refreshRateHz = _refreshRateHz.value,
                    batteryTempC = _batteryTempC.value,
                    batteryLevel = _batteryLevel.value,
                    elapsedSeconds = _elapsedSeconds.value,
                    minRamPercent = if (hasRecordedRamSample) _minRamPercent.value else _freeRamPercent.value,
                    peakTempC = _peakTempC.value,
                    isMinimized = _isMinimized.value,
                    isLocked = _isLocked.value,
                    isEcoLimiterActive = _isEcoLimiterActive.value,
                    activePreset = _activeProfilePreset.value,
                    hudSettings = _currentHudSettings.value,
                    framePacingSnapshot = _framePacingSnapshot.value,
                    isQuickControlsExpanded = _isQuickControlsExpanded.value,
                    isQuickDndActive = _isQuickDndActive.value,
                    quickBoostStatus = _quickBoostStatus.value,
                    onToggleMinimize = { _isMinimized.value = !_isMinimized.value },
                    onToggleLock = { setHudLocked(!_isLocked.value) },
                    onToggleQuickControls = { _isQuickControlsExpanded.value = !_isQuickControlsExpanded.value },
                    onQuickRamBoost = { triggerQuickRamBoost() },
                    onQuickToggleCrosshair = { toggleQuickCrosshair() },
                    onQuickToggleDnd = { toggleQuickDnd() },
                    onQuickToggleAlerts = { toggleQuickAlerts() },
                    onQuickCycleOpacity = { cycleQuickOpacity() },
                    onFinish = { finishAndRecordSession() },
                    onDrag = { dx, dy ->
                        if (!_isLocked.value) {
                            val currentMetrics = resources.displayMetrics
                            val viewW = width.takeIf { it > 0 } ?: 120
                            val viewH = height.takeIf { it > 0 } ?: 120
                            val maxX = (currentMetrics.widthPixels - viewW).coerceAtLeast(0)
                            val maxY = (currentMetrics.heightPixels - viewH).coerceAtLeast(0)
                            layoutParams.x = (layoutParams.x + dx.toInt()).coerceIn(0, maxX)
                            layoutParams.y = (layoutParams.y + dy.toInt()).coerceIn(0, maxY)
                            try {
                                windowManager?.updateViewLayout(this@apply, layoutParams)
                            } catch (_: Exception) {
                            }
                        }
                    },
                    onDragEnd = {
                        if (!_isLocked.value) {
                            val currentMetrics = resources.displayMetrics
                            val viewW = width.takeIf { it > 0 } ?: 120
                            val edgeMargin = (10 * currentMetrics.density).toInt()
                            val maxX = (currentMetrics.widthPixels - viewW - edgeMargin).coerceAtLeast(edgeMargin)
                            val centerX = layoutParams.x + viewW / 2
                            val snappedX = if (centerX < currentMetrics.widthPixels / 2) edgeMargin else maxX
                            layoutParams.x = snappedX
                            try {
                                windowManager?.updateViewLayout(this@apply, layoutParams)
                            } catch (_: Exception) {
                            }
                            getSharedPreferences("hud_prefs", Context.MODE_PRIVATE).edit()
                                .putInt("hud_x", layoutParams.x)
                                .putInt("hud_y", layoutParams.y)
                                .apply()
                        }
                    }
                )
            }
        }

        overlayView = composeView

        try {
            windowManager?.addView(composeView, layoutParams)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun updateCrosshairWindow() {
        val shouldShow = Settings.canDrawOverlays(this) && _currentHudSettings.value.isCrosshairEnabled
        if (!shouldShow) {
            removeCrosshairWindow()
            return
        }
        if (crosshairView != null) return

        val wm = windowManager ?: (getSystemService(Context.WINDOW_SERVICE) as WindowManager).also { windowManager = it }
        val owner = serviceLifecycleOwner ?: ServiceLifecycleOwner().apply { onCreate() }.also { serviceLifecycleOwner = it }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent {
                val settings = _currentHudSettings.value
                CrosshairReticle(
                    style = settings.crosshairStyle,
                    colorHex = settings.crosshairColorHex,
                    sizeDp = settings.crosshairSizeDp,
                    opacity = settings.crosshairOpacity,
                    thicknessDp = settings.crosshairThicknessDp
                )
            }
        }
        crosshairView = view
        try {
            wm.addView(view, params)
        } catch (e: Exception) {
            e.printStackTrace()
            crosshairView = null
        }
    }

    private fun removeCrosshairWindow() {
        crosshairView?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (_: Exception) {
            }
            crosshairView = null
        }
    }

    private fun startStatsPolling() {
        pollingJob?.cancel()
        pollingJob = serviceScope.launch {
            while (isActive) {
                val stats = withContext(Dispatchers.IO) {
                    val ping = deviceMonitor?.measureNetworkLatency() ?: 0
                    deviceMonitor?.readCurrentStats(ping)
                }
                if (stats != null) {
                    val settings = _currentHudSettings.value
                    _freeRamPercent.value = stats.freeRamPercent
                    val freeGb = stats.freeRamBytes / (1024.0 * 1024.0 * 1024.0)
                    _freeRamGb.value = if (stats.totalRamBytes > 0) {
                        getString(R.string.unit_gb_fmt, String.format(Locale.getDefault(), "%.1f", freeGb))
                    } else {
                        getString(R.string.val_unavailable)
                    }
                    _latencyMs.value = stats.networkLatencyMs
                    if (stats.networkLatencyMs > 0) {
                        appendBoundedSample(sessionPingSamples, stats.networkLatencyMs)
                    }
                    _batteryTempC.value = stats.batteryTempC
                    _batteryLevel.value = stats.batteryLevel

                    if (settings.isAutoRefreshRateLimiterEnabled &&
                        stats.batteryLevel in 1..settings.lowBatteryRefreshRateThreshold
                    ) {
                        _refreshRateHz.value = settings.limitedRefreshRateHz
                        _isEcoLimiterActive.value = true
                    } else {
                        _refreshRateHz.value = stats.screenRefreshRateHz
                        _isEcoLimiterActive.value = false
                    }

                    hasRecordedRamSample = true
                    _minRamPercent.value = minOf(_minRamPercent.value, stats.freeRamPercent)
                    _peakTempC.value = if (_peakTempC.value == 0f) {
                        stats.batteryTempC
                    } else {
                        maxOf(_peakTempC.value, stats.batteryTempC)
                    }
                }

                _elapsedSeconds.value = (System.currentTimeMillis() - sessionStartTime) / 1000
                delay(1500)
            }
        }
    }

    private fun finishAndRecordSession() {
        if (isFinishingSession) return
        isFinishingSession = true
        pollingJob?.cancel()
        framePacingMonitor?.stop()
        serviceScope.launch {
            val duration = System.currentTimeMillis() - sessionStartTime
            val durationSafe = duration.coerceAtLeast(1000L)

            val avgLatency = if (sessionPingSamples.isNotEmpty()) {
                sessionPingSamples.average().roundToInt()
            } else {
                _latencyMs.value
            }

            val jitter = if (sessionPingSamples.size >= 2) {
                val diffs = sessionPingSamples.zipWithNext { a, b -> abs(b - a) }
                diffs.average().roundToInt()
            } else {
                0
            }

            val minRam = if (hasRecordedRamSample) _minRamPercent.value else _freeRamPercent.value
            val peakTemp = maxOf(_peakTempC.value, _batteryTempC.value)
            val avgFps = if (sessionFpsSamples.isNotEmpty()) sessionFpsSamples.average().roundToInt() else 0
            val avgJank = if (sessionJankSamples.isNotEmpty()) sessionJankSamples.average().roundToInt() else 0

            val pingScore = if (avgLatency <= 0) 0 else (100 - (avgLatency - 20) * 0.45 - jitter * 0.5).roundToInt().coerceIn(20, 100)
            val memoryScore = (minRam * 1.8).roundToInt().coerceIn(25, 100)
            val tempScore = if (peakTemp <= 0f) 0 else (100 - (peakTemp - 25) * 4).roundToInt().coerceIn(20, 100)
            val overallScore = buildList {
                add(memoryScore)
                if (pingScore > 0) add(pingScore)
                if (tempScore > 0) add(tempScore)
            }.average().roundToInt()

            val summary = buildString {
                when {
                    minRam >= 40 -> append(getString(R.string.session_mem_comfortable))
                    minRam >= 25 -> append(getString(R.string.session_mem_moderate))
                    else -> append(getString(R.string.session_mem_tight))
                }
                append(" ")
                when {
                    peakTemp <= 0f -> append(getString(R.string.session_temp_na))
                    peakTemp <= 35f -> append(getString(R.string.session_temp_cool))
                    else -> append(getString(R.string.session_temp_warm))
                }
                if (avgFps > 0) {
                    append(" ")
                    append(getString(R.string.session_fps_jank_fmt, avgFps, avgJank))
                }
            }

            val session = GameSession(
                packageName = activeGamePackage,
                gameTitle = _activeGameTitle.value,
                startTime = sessionStartTime,
                durationMillis = durationSafe,
                avgLatencyMs = avgLatency,
                pingJitterMs = jitter,
                minFreeRamPercent = minRam,
                peakBatteryTempC = peakTemp,
                overallScore = overallScore,
                pingScore = pingScore,
                memoryScore = memoryScore,
                tempScore = tempScore,
                summaryText = summary
            )

            withContext(Dispatchers.IO) {
                gameRepository?.saveSession(session)
                val prefs = getSharedPreferences("app_user_feedback_prefs", Context.MODE_PRIVATE)
                val count = prefs.getInt("completed_session_count", 0) + 1
                prefs.edit().putInt("completed_session_count", count).apply()
            }

            try {
                val intent = Intent(this@HudOverlayService, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("SHOW_SESSION_REPORT_PKG", activeGamePackage)
                }
                startActivity(intent)
            } catch (_: Exception) {
            }

            stopSelf()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            getSharedPreferences("hud_prefs", Context.MODE_PRIVATE)
                .unregisterOnSharedPreferenceChangeListener(hudPrefsListener)
        } catch (_: Exception) {
        }
        if (restoreDndOnDestroy) {
            restoreDndOnDestroy = false
            gameModeManager?.restoreDoNotDisturb()
        }
        pollingJob?.cancel()
        framePacingMonitor?.stop()
        framePacingMonitor = null
        serviceScope.cancel()
        removeCrosshairWindow()
        overlayLayoutParams = null
        if (overlayView != null) {
            try {
                windowManager?.removeView(overlayView)
            } catch (_: Exception) {
            }
            overlayView = null
        }
        serviceLifecycleOwner?.onDestroy()
        serviceLifecycleOwner = null
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val MAX_SESSION_SAMPLES = 3600
        const val CHANNEL_ID = "game_hud_channel"
        const val NOTIFICATION_ID = 2026
        const val ACTION_STOP_HUD = "ACTION_STOP_HUD"
        const val ACTION_TOGGLE_LOCK = "ACTION_TOGGLE_LOCK"
        const val EXTRA_GAME_PACKAGE = "EXTRA_GAME_PACKAGE"
        const val EXTRA_GAME_TITLE = "EXTRA_GAME_TITLE"
        const val EXTRA_PROFILE_PRESET = "EXTRA_PROFILE_PRESET"
        const val EXTRA_HUD_STYLE = "EXTRA_HUD_STYLE"
        const val EXTRA_HUD_OPACITY = "EXTRA_HUD_OPACITY"
        const val EXTRA_HUD_ECO_LIMITER = "EXTRA_HUD_ECO_LIMITER"
        const val EXTRA_HUD_START_MINIMIZED = "EXTRA_HUD_START_MINIMIZED"
        const val EXTRA_KEEP_SCREEN_AWAKE = "EXTRA_KEEP_SCREEN_AWAKE"
        const val EXTRA_RESTORE_DND_ON_STOP = "EXTRA_RESTORE_DND_ON_STOP"
        const val EXTRA_CROSSHAIR_ENABLED = "EXTRA_CROSSHAIR_ENABLED"
        const val EXTRA_CROSSHAIR_STYLE = "EXTRA_CROSSHAIR_STYLE"
        const val EXTRA_CROSSHAIR_COLOR_HEX = "EXTRA_CROSSHAIR_COLOR_HEX"
    }
}

private class ServiceLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    fun onCreate() {
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }
}

@Composable
fun HudOverlayContent(
    gameTitle: String,
    freeRamPercent: Int,
    freeRamGb: String,
    latencyMs: Int,
    refreshRateHz: Int,
    batteryTempC: Float,
    batteryLevel: Int = 0,
    elapsedSeconds: Long,
    minRamPercent: Int,
    peakTempC: Float,
    isMinimized: Boolean,
    isLocked: Boolean = false,
    isEcoLimiterActive: Boolean = false,
    activePreset: GameProfilePreset = GameProfilePreset.GLOBAL_DEFAULT,
    hudSettings: HudSettings = HudSettings(),
    framePacingSnapshot: com.example.system.FramePacingSnapshot = com.example.system.FramePacingSnapshot(),
    isQuickControlsExpanded: Boolean = false,
    isQuickDndActive: Boolean = false,
    quickBoostStatus: String? = null,
    onToggleMinimize: () -> Unit,
    onToggleLock: () -> Unit = {},
    onToggleQuickControls: () -> Unit = {},
    onQuickRamBoost: () -> Unit = {},
    onQuickToggleCrosshair: () -> Unit = {},
    onQuickToggleDnd: () -> Unit = {},
    onQuickToggleAlerts: () -> Unit = {},
    onQuickCycleOpacity: () -> Unit = {},
    onFinish: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit = {}
) {
    val style = hudSettings.visualStyle
    val opacity = hudSettings.backgroundOpacity.coerceIn(0.2f, 1.0f)
    val textScale = hudSettings.textSizeScale.coerceIn(0.75f, 1.4f)
    val accentColor = style.primaryColor
    val backgroundColor = style.backgroundColor.copy(alpha = opacity)
    val borderColor = style.borderColor.copy(alpha = (opacity + 0.15f).coerceAtMost(1.0f))

    val isLowRam = freeRamPercent in 1 until hudSettings.warnLowRamThreshold
    val isHighTemp = batteryTempC >= hudSettings.warnHighTempThreshold
    val isPingSpike = latencyMs >= hudSettings.warnHighPingThreshold
    val ramRingColor = if (isLowRam) WarningAmber else accentColor
    val unavailableText = stringResource(R.string.val_unavailable)

    val activeAlertKey: String? = if (hudSettings.isLiveHudAlertsEnabled) {
        when {
            isHighTemp -> "TEMP"
            isPingSpike -> "PING"
            isLowRam -> "RAM"
            else -> null
        }
    } else {
        null
    }

    var dismissedAlertKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(activeAlertKey) {
        if (activeAlertKey == null || activeAlertKey != dismissedAlertKey) {
            if (activeAlertKey == null) dismissedAlertKey = null
        }
    }

    val isAlertBannerVisible = activeAlertKey != null && activeAlertKey != dismissedAlertKey
    val alertAccentColor = when (activeAlertKey) {
        "TEMP", "PING" -> CriticalRed
        "RAM" -> WarningAmber
        else -> borderColor
    }
    val alertBannerText = when (activeAlertKey) {
        "TEMP" -> stringResource(
            R.string.hud_alert_high_temp_fmt,
            String.format(Locale.getDefault(), "%.1f", batteryTempC)
        )
        "PING" -> stringResource(R.string.hud_alert_ping_spike_fmt, latencyMs)
        "RAM" -> stringResource(R.string.hud_alert_low_ram_fmt, freeRamPercent)
        else -> null
    }

    var breakSnoozedUntilSec by remember(hudSettings.breakReminderMinutes) { mutableStateOf(0L) }
    val showBreakReminder = BreakReminderHelper.shouldShowReminder(
        elapsedSeconds = elapsedSeconds,
        intervalMinutes = hudSettings.breakReminderMinutes,
        snoozedUntilSeconds = breakSnoozedUntilSec
    )

    val animatedRamProgress by animateFloatAsState(
        targetValue = (freeRamPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "hud_ram_progress"
    )

    val pulseTransition = rememberInfiniteTransition(label = "hud_live_dot")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hud_dot_alpha"
    )
    val alertPulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hud_alert_pulse"
    )

    val minutes = elapsedSeconds / 60
    val seconds = elapsedSeconds % 60
    val timeFormatted = String.format(Locale.getDefault(), "%02d:%02d:%02d", elapsedSeconds / 3600, minutes % 60, seconds)

    var roundTimerSeconds by remember { mutableStateOf(0L) }
    var isRoundTimerRunning by remember { mutableStateOf(false) }
    LaunchedEffect(isRoundTimerRunning) {
        while (isRoundTimerRunning) {
            delay(1000L)
            roundTimerSeconds += 1L
        }
    }

    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isVisible = true
    }

    val latestOnDrag by rememberUpdatedState(onDrag)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestIsLocked by rememberUpdatedState(isLocked)

    val dragModifier = Modifier.pointerInput(Unit) {
        detectDragGestures(
            onDragEnd = {
                if (!latestIsLocked) {
                    latestOnDragEnd()
                }
            },
            onDrag = { change, dragAmount ->
                if (!latestIsLocked) {
                    change.consume()
                    latestOnDrag(dragAmount.x, dragAmount.y)
                }
            }
        )
    }

    val effectiveBorderColor = if (isAlertBannerVisible) {
        alertAccentColor.copy(alpha = alertPulseAlpha)
    } else {
        borderColor
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.90f),
        exit = fadeOut(tween(180))
    ) {
        if (isMinimized) {
            // Ultra-Compact Edge Pill showing live Ping, Temp & Free RAM at a glance
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = dragModifier
                    .clip(RoundedCornerShape(50))
                    .background(backgroundColor)
                    .border(
                        width = if (isAlertBannerVisible) 2.dp else 1.5.dp,
                        color = effectiveBorderColor,
                        shape = RoundedCornerShape(50)
                    )
                    .clickable { onToggleMinimize() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                if (isAlertBannerVisible) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = alertBannerText,
                        tint = alertAccentColor,
                        modifier = Modifier
                            .size((13f * textScale.coerceAtMost(1.2f)).dp)
                            .alpha(alertPulseAlpha)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(if (isHighTemp || isLowRam || isPingSpike) WarningAmber else accentColor)
                    )
                }

                if (hudSettings.showNetworkLatency) {
                    Text(
                        text = if (latencyMs > 0) stringResource(R.string.unit_ms_fmt, latencyMs) else unavailableText,
                        color = when {
                            latencyMs <= 0 -> Color(0xFF94A3B8)
                            isPingSpike -> CriticalRed
                            latencyMs > (hudSettings.warnHighPingThreshold * 0.75f) -> WarningAmber
                            else -> NeonGreen
                        },
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = (10f * textScale).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                if (hudSettings.showBatteryTemp) {
                    Text(
                        text = if (batteryTempC > 0f) String.format(Locale.getDefault(), "%.0f°C", batteryTempC) else unavailableText,
                        color = if (isHighTemp) WarningAmber else Color.White,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = (10f * textScale).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                if (hudSettings.showFreeRam) {
                    Text(
                        text = stringResource(R.string.hud_pill_ram_fmt, freeRamPercent),
                        color = if (isLowRam) WarningAmber else accentColor,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = (10f * textScale).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                if (hudSettings.showFpsMeter && framePacingSnapshot.fps > 0) {
                    Text(
                        text = stringResource(R.string.hud_pill_fps_fmt, framePacingSnapshot.fps),
                        color = when (framePacingSnapshot.grade) {
                            com.example.system.FrameStabilityGrade.SMOOTH -> NeonGreen
                            com.example.system.FrameStabilityGrade.MINOR_JANK -> WarningAmber
                            com.example.system.FrameStabilityGrade.STUTTERING -> CriticalRed
                        },
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = (10f * textScale).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                if (isLocked) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = stringResource(R.string.hud_locked_badge),
                        tint = WarningAmber,
                        modifier = Modifier.size((12f * textScale.coerceAtMost(1.2f)).dp)
                    )
                }

                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.hud_expand_cd),
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size((14f * textScale.coerceAtMost(1.2f)).dp)
                )
            }
        } else {
            val minWidthDp = (242f * textScale.coerceAtLeast(0.92f)).dp
            val maxWidthDp = (292f * textScale.coerceAtLeast(0.95f)).dp

            Box(
                modifier = dragModifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(backgroundColor)
                    .border(
                        width = if (isAlertBannerVisible) 2.dp else 1.5.dp,
                        color = effectiveBorderColor,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(11.dp)
                    .widthIn(min = minWidthDp, max = maxWidthDp)
            ) {
                Column {
                    // Header Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .alpha(dotAlpha)
                                    .clip(CircleShape)
                                    .background(accentColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.hud_title_header),
                                color = Color.White,
                                fontFamily = DisplayFontFamily,
                                fontSize = (11f * textScale).sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                maxLines = 1
                            )
                            if (activePreset != GameProfilePreset.GLOBAL_DEFAULT) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(accentColor.copy(alpha = 0.2f))
                                        .border(0.75.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = stringResource(activePreset.displayNameRes).uppercase(Locale.getDefault()),
                                        color = accentColor,
                                        fontFamily = DisplayFontFamily,
                                        fontSize = (7.5f * textScale).sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (isQuickControlsExpanded) accentColor.copy(alpha = 0.24f) else Color.Transparent)
                                    .clickable { onToggleQuickControls() }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = stringResource(R.string.hud_quick_controls_cd),
                                    tint = if (isQuickControlsExpanded) accentColor else Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (isLocked) WarningAmber.copy(alpha = 0.2f) else Color.Transparent)
                                    .clickable { onToggleLock() }
                            ) {
                                Icon(
                                    imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = stringResource(
                                        if (isLocked) R.string.hud_unlock_cd else R.string.hud_lock_cd
                                    ),
                                    tint = if (isLocked) WarningAmber else Color.White.copy(alpha = 0.78f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable { onToggleMinimize() }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowUp,
                                    contentDescription = stringResource(R.string.hud_minimize_cd),
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable { onFinish() }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.hud_close_cd),
                                    tint = CriticalRed,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    AnimatedVisibility(
                        visible = isAlertBannerVisible && alertBannerText != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(alertAccentColor.copy(alpha = 0.22f))
                                .border(1.dp, alertAccentColor.copy(alpha = alertPulseAlpha), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = alertAccentColor,
                                    modifier = Modifier.size((13f * textScale.coerceAtMost(1.2f)).dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = alertBannerText ?: "",
                                    color = Color.White,
                                    fontFamily = TelemetryMonoFontFamily,
                                    fontSize = (9f * textScale).sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable { dismissedAlertKey = activeAlertKey }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.hud_alert_dismiss_cd),
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showBreakReminder,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        val breakMinutes = (elapsedSeconds / 60L).toInt().coerceAtLeast(hudSettings.breakReminderMinutes)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF00E5FF).copy(alpha = 0.16f))
                                .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.hud_break_banner_fmt, breakMinutes),
                                color = Color.White,
                                fontFamily = TelemetryMonoFontFamily,
                                fontSize = (8.8f * textScale).sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF00E5FF).copy(alpha = 0.25f))
                                        .clickable {
                                            breakSnoozedUntilSec = BreakReminderHelper.nextSnoozeSeconds(elapsedSeconds)
                                        }
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.hud_break_snooze),
                                        color = Color(0xFF00E5FF),
                                        fontFamily = DisplayFontFamily,
                                        fontSize = (8f * textScale).sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            breakSnoozedUntilSec = BreakReminderHelper.nextCycleSeconds(
                                                elapsedSeconds,
                                                hudSettings.breakReminderMinutes
                                            )
                                        }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.hud_break_dismiss_cd),
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Stats Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // RAM Gauge
                        val gaugeSize = (62f * textScale.coerceIn(0.88f, 1.2f)).dp
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(gaugeSize)
                        ) {
                            CircularProgressIndicator(
                                progress = { animatedRamProgress },
                                modifier = Modifier.fillMaxSize(),
                                color = ramRingColor,
                                trackColor = Color(0xFF21262D),
                                strokeWidth = 5.dp
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$freeRamPercent%",
                                    color = if (isLowRam) WarningAmber else Color.White,
                                    fontFamily = TelemetryMonoFontFamily,
                                    fontSize = (13f * textScale).sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.hud_free_ram_cap),
                                    color = Color(0xFF94A3B8),
                                    fontSize = (7f * textScale).sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Metrics List
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (hudSettings.showFreeRam) {
                                HudMetricRow(
                                    label = stringResource(R.string.free_ram),
                                    value = freeRamGb,
                                    valueColor = if (isLowRam) WarningAmber else Color.White,
                                    textScale = textScale
                                )
                            }
                            if (hudSettings.showNetworkLatency) {
                                HudMetricRow(
                                    label = stringResource(R.string.hud_ping_label),
                                    value = if (latencyMs > 0) stringResource(R.string.unit_ms_fmt, latencyMs) else unavailableText,
                                    valueColor = when {
                                        latencyMs <= 0 -> Color(0xFF94A3B8)
                                        isPingSpike -> CriticalRed
                                        latencyMs > (hudSettings.warnHighPingThreshold * 0.75f) -> WarningAmber
                                        else -> NeonGreen
                                    },
                                    textScale = textScale
                                )
                            }
                            if (hudSettings.showScreenRefreshRate) {
                                HudMetricRow(
                                    label = stringResource(
                                        if (isEcoLimiterActive) R.string.hud_refresh_eco else R.string.hud_refresh_label
                                    ),
                                    value = if (refreshRateHz > 0) stringResource(R.string.unit_hz_fmt, refreshRateHz) else unavailableText,
                                    valueColor = if (isEcoLimiterActive) NeonGreen else Color.White,
                                    textScale = textScale
                                )
                            }
                            if (hudSettings.showBatteryTemp) {
                                HudMetricRow(
                                    label = stringResource(R.string.battery_temp),
                                    value = if (batteryTempC > 0f) String.format(Locale.getDefault(), "%.1f°C", batteryTempC) else unavailableText,
                                    valueColor = if (isHighTemp) CriticalRed else Color.White,
                                    textScale = textScale
                                )
                            }
                            if (hudSettings.showBatteryLevel) {
                                HudMetricRow(
                                    label = stringResource(R.string.hud_battery_label),
                                    value = if (batteryLevel > 0) "$batteryLevel%" else unavailableText,
                                    valueColor = if (batteryLevel in 1..20) WarningAmber else Color.White,
                                    textScale = textScale
                                )
                            }
                            if (hudSettings.showFpsMeter) {
                                val fpsVal = if (framePacingSnapshot.fps > 0) {
                                    stringResource(
                                        R.string.hud_fps_value_fmt,
                                        framePacingSnapshot.fps,
                                        String.format(Locale.getDefault(), "%.1f", framePacingSnapshot.avgFrameTimeMs)
                                    )
                                } else {
                                    unavailableText
                                }
                                val fpsColor = when (framePacingSnapshot.grade) {
                                    com.example.system.FrameStabilityGrade.SMOOTH -> NeonGreen
                                    com.example.system.FrameStabilityGrade.MINOR_JANK -> WarningAmber
                                    com.example.system.FrameStabilityGrade.STUTTERING -> CriticalRed
                                }
                                HudMetricRow(
                                    label = stringResource(R.string.hud_fps_label),
                                    value = fpsVal,
                                    valueColor = if (framePacingSnapshot.fps > 0) fpsColor else Color.White,
                                    textScale = textScale
                                )
                            }
                        }
                    }

                    if (hudSettings.showFpsMeter) {
                        Spacer(modifier = Modifier.height(7.dp))
                        HudFramePacingBar(
                            snapshot = framePacingSnapshot,
                            textScale = textScale,
                            accentColor = accentColor
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 1.dp)
                    Spacer(modifier = Modifier.height(6.dp))

                    // Session Info
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = gameTitle.ifBlank { stringResource(R.string.active_game_default) },
                            color = Color.White,
                            fontFamily = DisplayFontFamily,
                            fontSize = (11f * textScale).sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (isLocked) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(WarningAmber.copy(alpha = 0.16f))
                                        .border(1.dp, WarningAmber.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.hud_locked_badge),
                                        color = WarningAmber,
                                        fontFamily = TelemetryMonoFontFamily,
                                        fontSize = (7.5f * textScale).sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .border(1.dp, accentColor, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (isEcoLimiterActive) R.string.hud_badge_eco else R.string.hud_badge_live
                                    ),
                                    color = accentColor,
                                    fontFamily = TelemetryMonoFontFamily,
                                    fontSize = (8f * textScale).sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = stringResource(R.string.hud_playing_time), color = Color(0xFF94A3B8), fontSize = (8f * textScale).sp)
                            Text(
                                text = timeFormatted,
                                color = Color.White,
                                fontFamily = TelemetryMonoFontFamily,
                                fontSize = (10f * textScale).sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = stringResource(R.string.hud_min_ram), color = Color(0xFF94A3B8), fontSize = (8f * textScale).sp)
                            Text(
                                text = "$minRamPercent%",
                                color = Color.White,
                                fontFamily = TelemetryMonoFontFamily,
                                fontSize = (10f * textScale).sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = stringResource(R.string.hud_peak_temp), color = Color(0xFF94A3B8), fontSize = (8f * textScale).sp)
                            Text(
                                text = if (peakTempC > 0f) String.format(Locale.getDefault(), "%.1f°C", peakTempC) else unavailableText,
                                color = if (peakTempC > hudSettings.warnHighTempThreshold) WarningAmber else Color.White,
                                fontFamily = TelemetryMonoFontFamily,
                                fontSize = (10f * textScale).sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isQuickControlsExpanded,
                        enter = expandVertically(
                            animationSpec = androidx.compose.animation.core.spring(
                                dampingRatio = 0.78f,
                                stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                            )
                        ) + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, borderColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.hud_quick_controls_title),
                                color = accentColor,
                                fontFamily = DisplayFontFamily,
                                fontSize = (8.5f * textScale).sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.7.sp
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HudQuickControlChip(
                                    icon = Icons.Default.Bolt,
                                    label = stringResource(R.string.hud_qc_boost),
                                    isActive = quickBoostStatus != null,
                                    accentColor = NeonGreen,
                                    textScale = textScale,
                                    onClick = onQuickRamBoost,
                                    modifier = Modifier.weight(1f)
                                )
                                HudQuickControlChip(
                                    icon = Icons.Default.CenterFocusStrong,
                                    label = stringResource(
                                        if (hudSettings.isCrosshairEnabled) R.string.hud_qc_reticle_on else R.string.hud_qc_reticle_off
                                    ),
                                    isActive = hudSettings.isCrosshairEnabled,
                                    accentColor = accentColor,
                                    textScale = textScale,
                                    onClick = onQuickToggleCrosshair,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HudQuickControlChip(
                                    icon = Icons.Default.DoNotDisturbOn,
                                    label = stringResource(
                                        if (isQuickDndActive) R.string.hud_qc_dnd_on else R.string.hud_qc_dnd_off
                                    ),
                                    isActive = isQuickDndActive,
                                    accentColor = WarningAmber,
                                    textScale = textScale,
                                    onClick = onQuickToggleDnd,
                                    modifier = Modifier.weight(1f)
                                )
                                HudQuickControlChip(
                                    icon = if (hudSettings.isLiveHudAlertsEnabled) {
                                        Icons.Default.NotificationsActive
                                    } else {
                                        Icons.Default.NotificationsOff
                                    },
                                    label = stringResource(
                                        if (hudSettings.isLiveHudAlertsEnabled) R.string.hud_qc_alerts_on else R.string.hud_qc_alerts_off
                                    ),
                                    isActive = hudSettings.isLiveHudAlertsEnabled,
                                    accentColor = accentColor,
                                    textScale = textScale,
                                    onClick = onQuickToggleAlerts,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Round Timer + Opacity strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val roundFormatted = String.format(
                                    Locale.getDefault(),
                                    "%02d:%02d",
                                    roundTimerSeconds / 60L,
                                    roundTimerSeconds % 60L
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .weight(1.35f)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Timer,
                                            contentDescription = null,
                                            tint = if (isRoundTimerRunning) NeonGreen else Color(0xFF94A3B8),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = roundFormatted,
                                            color = Color.White,
                                            fontFamily = TelemetryMonoFontFamily,
                                            fontSize = (9f * textScale).sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(accentColor.copy(alpha = 0.22f))
                                                .clickable { isRoundTimerRunning = !isRoundTimerRunning }
                                        ) {
                                            Icon(
                                                imageVector = if (isRoundTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = stringResource(R.string.hud_qc_timer_toggle_cd),
                                                tint = accentColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.10f))
                                                .clickable {
                                                    isRoundTimerRunning = false
                                                    roundTimerSeconds = 0L
                                                }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = stringResource(R.string.hud_qc_timer_reset_cd),
                                                tint = Color.White.copy(alpha = 0.85f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }

                                HudQuickControlChip(
                                    icon = Icons.Default.Opacity,
                                    label = "${(opacity * 100f).roundToInt()}%",
                                    isActive = true,
                                    accentColor = Color(0xFF94A3B8),
                                    textScale = textScale,
                                    onClick = onQuickCycleOpacity,
                                    modifier = Modifier.weight(0.75f)
                                )
                            }

                            if (!quickBoostStatus.isNullOrBlank()) {
                                Text(
                                    text = quickBoostStatus,
                                    color = NeonGreen,
                                    fontFamily = TelemetryMonoFontFamily,
                                    fontSize = (8.5f * textScale).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = onFinish,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((32f * textScale.coerceIn(0.95f, 1.25f)).dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor.copy(alpha = 0.14f),
                            contentColor = accentColor
                        ),
                        shape = RoundedCornerShape(8.dp),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                            brush = SolidColor(accentColor.copy(alpha = 0.8f))
                        ),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.hud_finish_session),
                            fontFamily = DisplayFontFamily,
                            fontSize = (10f * textScale).sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudQuickControlChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isActive: Boolean,
    accentColor: Color,
    textScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (isActive) accentColor.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f))
            .border(
                width = 0.8.dp,
                color = if (isActive) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(7.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isActive) accentColor else Color.White.copy(alpha = 0.7f),
            modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = if (isActive) Color.White else Color.White.copy(alpha = 0.78f),
            fontFamily = DisplayFontFamily,
            fontSize = (8.5f * textScale).sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HudMetricRow(
    label: String,
    value: String,
    valueColor: Color = Color.White,
    textScale: Float = 1.0f
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFF94A3B8),
            fontSize = (9f * textScale).sp,
            maxLines = 1
        )
        Text(
            text = value,
            color = valueColor,
            fontFamily = TelemetryMonoFontFamily,
            fontSize = (9f * textScale).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun HudFramePacingBar(
    snapshot: com.example.system.FramePacingSnapshot,
    textScale: Float,
    accentColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.hud_frame_pacing_title),
                color = Color.White.copy(alpha = 0.85f),
                fontFamily = DisplayFontFamily,
                fontSize = (8f * textScale).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.hud_frame_jank_pct_fmt, snapshot.jankPercent),
                    color = when (snapshot.grade) {
                        com.example.system.FrameStabilityGrade.SMOOTH -> NeonGreen
                        com.example.system.FrameStabilityGrade.MINOR_JANK -> WarningAmber
                        com.example.system.FrameStabilityGrade.STUTTERING -> CriticalRed
                    },
                    fontFamily = TelemetryMonoFontFamily,
                    fontSize = (8.5f * textScale).sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(
                        R.string.hud_frame_p95_fmt,
                        if (snapshot.p95FrameTimeMs > 0f) String.format(Locale.getDefault(), "%.1f", snapshot.p95FrameTimeMs) else "--"
                    ),
                    color = Color(0xFF94A3B8),
                    fontFamily = TelemetryMonoFontFamily,
                    fontSize = (8f * textScale).sp
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height((16f * textScale.coerceIn(0.9f, 1.2f)).dp)
        ) {
            val bars = snapshot.recentFrameTimesMs
            val targetBudgetMs = 1000f / snapshot.targetRefreshHz.toFloat().coerceAtLeast(30f)
            val maxDisplayMs = (targetBudgetMs * 2.2f).coerceAtLeast(33.3f)
            val barCount = 20
            val spacing = 2.dp.toPx()
            val totalSpacing = spacing * (barCount - 1)
            val barWidth = ((size.width - totalSpacing) / barCount).coerceAtLeast(2f)

            // Draw target budget reference line
            val budgetY = size.height * (1f - (targetBudgetMs / maxDisplayMs).coerceIn(0.1f, 0.9f))
            drawLine(
                color = Color.White.copy(alpha = 0.25f),
                start = androidx.compose.ui.geometry.Offset(0f, budgetY),
                end = androidx.compose.ui.geometry.Offset(size.width, budgetY),
                strokeWidth = 1.dp.toPx()
            )

            for (i in 0 until barCount) {
                val sampleIdx = bars.size - barCount + i
                val deltaMs = if (sampleIdx in bars.indices) bars[sampleIdx] else targetBudgetMs
                val ratio = (deltaMs / maxDisplayMs).coerceIn(0.08f, 1f)
                val barH = size.height * ratio
                val x = i * (barWidth + spacing)
                val y = size.height - barH

                val barColor = when {
                    sampleIdx !in bars.indices -> Color.White.copy(alpha = 0.15f)
                    deltaMs > targetBudgetMs * 1.35f -> CriticalRed
                    deltaMs > targetBudgetMs * 1.05f -> WarningAmber
                    else -> NeonGreen
                }

                drawRoundRect(
                    color = barColor,
                    topLeft = androidx.compose.ui.geometry.Offset(x, y),
                    size = androidx.compose.ui.geometry.Size(barWidth, barH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                )
            }
        }
    }
}
