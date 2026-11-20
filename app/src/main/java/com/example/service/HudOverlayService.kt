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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import com.example.data.db.GameDatabase
import com.example.data.model.GameSession
import com.example.data.model.HudSettings
import com.example.data.model.HudVisualStyle
import com.example.data.model.ThemeMode
import com.example.data.repository.GameRepository
import com.example.system.DeviceMonitor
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
    private var serviceLifecycleOwner: ServiceLifecycleOwner? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var pollingJob: Job? = null

    private var deviceMonitor: DeviceMonitor? = null
    private var gameRepository: GameRepository? = null

    // Active session tracking state
    private var activeGamePackage: String = ""
    private val _activeGameTitle = mutableStateOf("")
    private var sessionStartTime: Long = 0L

    private val _freeRamPercent = mutableStateOf(0)
    private val _freeRamGb = mutableStateOf("--")
    private val _latencyMs = mutableStateOf(0)
    private val _refreshRateHz = mutableStateOf(0)
    private val _batteryTempC = mutableStateOf(0f)
    private val _elapsedSeconds = mutableStateOf(0L)
    private val _minRamPercent = mutableStateOf(100)
    private val _peakTempC = mutableStateOf(0f)
    private val _isMinimized = mutableStateOf(false)
    private val _batteryLevel = mutableStateOf(0)
    private val _isEcoLimiterActive = mutableStateOf(false)
    private val _currentHudSettings = mutableStateOf(HudSettings())

    private val sessionPingSamples = mutableListOf<Int>()
    private var hasRecordedRamSample = false
    private var isFinishingSession = false

    override fun onCreate() {
        super.onCreate()
        deviceMonitor = DeviceMonitor(this)
        gameRepository = GameRepository(GameDatabase.getInstance(this).gameDao())
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_STOP_HUD) {
            stopSelf()
            return START_NOT_STICKY
        }

        activeGamePackage = intent?.getStringExtra(EXTRA_GAME_PACKAGE) ?: ""
        _activeGameTitle.value = intent?.getStringExtra(EXTRA_GAME_TITLE) ?: getString(R.string.active_game_default)
        _freeRamGb.value = getString(R.string.val_unavailable)
        sessionStartTime = System.currentTimeMillis()
        _minRamPercent.value = 100
        _peakTempC.value = 0f
        _elapsedSeconds.value = 0L
        hasRecordedRamSample = false
        isFinishingSession = false
        sessionPingSamples.clear()

        loadSavedHudSettings()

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
        startStatsPolling()

        return START_NOT_STICKY
    }

    private fun loadSavedHudSettings() {
        val prefs = getSharedPreferences("hud_prefs", Context.MODE_PRIVATE)
        val styleName = prefs.getString("visual_style", HudVisualStyle.CYBERPUNK_NEON.name)
        val style = HudVisualStyle.entries.firstOrNull { it.name == styleName } ?: HudVisualStyle.CYBERPUNK_NEON
        val themeName = prefs.getString("theme_mode", ThemeMode.SYSTEM.name)
        val theme = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM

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
            backgroundOpacity = prefs.getFloat("bg_opacity", 0.85f),
            textSizeScale = prefs.getFloat("text_size_scale", 1.0f),
            warnLowRamThreshold = prefs.getInt("warn_low_ram", 15),
            warnHighTempThreshold = prefs.getFloat("warn_high_temp", 40.0f),
            hudPositionX = prefs.getInt("hud_x", -1),
            hudPositionY = prefs.getInt("hud_y", -1)
        )
    }

    private fun shouldKeepScreenAwake(): Boolean {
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

        val mainIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val mainPendingIntent = PendingIntent.getActivity(
            this, 1, mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.hud_notif_title_fmt, _activeGameTitle.value))
            .setContentText(getString(R.string.hud_notif_text))
            .setSmallIcon(R.drawable.ic_hud_notification)
            .setContentIntent(mainPendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, getString(R.string.hud_stop_action), stopPendingIntent)
            .setOngoing(true)
            .build()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showOverlayWindow() {
        if (!Settings.canDrawOverlays(this)) {
            return
        }

        if (overlayView != null) return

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
                    isEcoLimiterActive = _isEcoLimiterActive.value,
                    hudSettings = _currentHudSettings.value,
                    onToggleMinimize = { _isMinimized.value = !_isMinimized.value },
                    onFinish = { finishAndRecordSession() },
                    onDrag = { dx, dy ->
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
                        getSharedPreferences("hud_prefs", Context.MODE_PRIVATE).edit()
                            .putInt("hud_x", layoutParams.x)
                            .putInt("hud_y", layoutParams.y)
                            .apply()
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
                        sessionPingSamples.add(stats.networkLatencyMs)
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
        pollingJob?.cancel()
        serviceScope.cancel()
        serviceLifecycleOwner?.onDestroy()
        serviceLifecycleOwner = null
        if (overlayView != null) {
            try {
                windowManager?.removeView(overlayView)
            } catch (_: Exception) {
            }
            overlayView = null
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "game_hud_channel"
        const val NOTIFICATION_ID = 2026
        const val ACTION_STOP_HUD = "ACTION_STOP_HUD"
        const val EXTRA_GAME_PACKAGE = "EXTRA_GAME_PACKAGE"
        const val EXTRA_GAME_TITLE = "EXTRA_GAME_TITLE"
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
    isEcoLimiterActive: Boolean = false,
    hudSettings: HudSettings = HudSettings(),
    onToggleMinimize: () -> Unit,
    onFinish: () -> Unit,
    onDrag: (Float, Float) -> Unit
) {
    val style = hudSettings.visualStyle
    val opacity = hudSettings.backgroundOpacity.coerceIn(0.2f, 1.0f)
    val accentColor = style.primaryColor
    val backgroundColor = style.backgroundColor.copy(alpha = opacity)
    val borderColor = style.borderColor.copy(alpha = (opacity + 0.15f).coerceAtMost(1.0f))

    val isLowRam = freeRamPercent in 1 until hudSettings.warnLowRamThreshold
    val isHighTemp = batteryTempC > hudSettings.warnHighTempThreshold
    val ramRingColor = if (isLowRam) WarningAmber else accentColor
    val unavailableText = stringResource(R.string.val_unavailable)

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

    val minutes = elapsedSeconds / 60
    val seconds = elapsedSeconds % 60
    val timeFormatted = String.format(Locale.getDefault(), "%02d:%02d:%02d", elapsedSeconds / 3600, minutes % 60, seconds)

    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isVisible = true
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.90f),
        exit = fadeOut(tween(180))
    ) {
        Box(
            modifier = Modifier
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.x, dragAmount.y)
                    }
                }
                .clip(RoundedCornerShape(14.dp))
                .background(backgroundColor)
                .border(1.5.dp, borderColor, RoundedCornerShape(14.dp))
                .padding(11.dp)
                .widthIn(min = 240.dp, max = 285.dp)
        ) {
            Column {
                // Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onToggleMinimize,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = if (isMinimized) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                contentDescription = stringResource(
                                    if (isMinimized) R.string.hud_expand_cd else R.string.hud_minimize_cd
                                ),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onFinish,
                            modifier = Modifier.size(26.dp)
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

                AnimatedVisibility(
                    visible = !isMinimized,
                    enter = fadeIn(tween(220)) + expandVertically(expandFrom = Alignment.Top),
                    exit = fadeOut(tween(180)) + shrinkVertically(shrinkTowards = Alignment.Top)
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))

                        // Stats Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // RAM Gauge
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(62.dp)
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
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = stringResource(R.string.hud_free_ram_cap),
                                        color = Color(0xFF94A3B8),
                                        fontSize = 7.sp,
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
                                        valueColor = if (isLowRam) WarningAmber else Color.White
                                    )
                                }
                                if (hudSettings.showNetworkLatency) {
                                    HudMetricRow(
                                        label = stringResource(R.string.hud_ping_label),
                                        value = if (latencyMs > 0) stringResource(R.string.unit_ms_fmt, latencyMs) else unavailableText,
                                        valueColor = when {
                                            latencyMs <= 0 -> Color(0xFF94A3B8)
                                            latencyMs > 120 -> CriticalRed
                                            latencyMs > 80 -> WarningAmber
                                            else -> NeonGreen
                                        }
                                    )
                                }
                                if (hudSettings.showScreenRefreshRate) {
                                    HudMetricRow(
                                        label = stringResource(
                                            if (isEcoLimiterActive) R.string.hud_refresh_eco else R.string.hud_refresh_label
                                        ),
                                        value = if (refreshRateHz > 0) stringResource(R.string.unit_hz_fmt, refreshRateHz) else unavailableText,
                                        valueColor = if (isEcoLimiterActive) NeonGreen else Color.White
                                    )
                                }
                                if (hudSettings.showBatteryTemp) {
                                    HudMetricRow(
                                        label = stringResource(R.string.battery_temp),
                                        value = if (batteryTempC > 0f) String.format(Locale.getDefault(), "%.1f°C", batteryTempC) else unavailableText,
                                        valueColor = if (isHighTemp) WarningAmber else Color.White
                                    )
                                }
                                if (hudSettings.showBatteryLevel) {
                                    HudMetricRow(
                                        label = stringResource(R.string.hud_battery_label),
                                        value = if (batteryLevel > 0) "$batteryLevel%" else unavailableText,
                                        valueColor = if (batteryLevel in 1..20) WarningAmber else Color.White
                                    )
                                }
                            }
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
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                            )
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
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(text = stringResource(R.string.hud_playing_time), color = Color(0xFF94A3B8), fontSize = 8.sp)
                                Text(
                                    text = timeFormatted,
                                    color = Color.White,
                                    fontFamily = TelemetryMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = stringResource(R.string.hud_min_ram), color = Color(0xFF94A3B8), fontSize = 8.sp)
                                Text(
                                    text = "$minRamPercent%",
                                    color = Color.White,
                                    fontFamily = TelemetryMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = stringResource(R.string.hud_peak_temp), color = Color(0xFF94A3B8), fontSize = 8.sp)
                                Text(
                                    text = if (peakTempC > 0f) String.format(Locale.getDefault(), "%.1f°C", peakTempC) else unavailableText,
                                    color = if (peakTempC > hudSettings.warnHighTempThreshold) WarningAmber else Color.White,
                                    fontFamily = TelemetryMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = onFinish,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp),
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
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudMetricRow(label: String, value: String, valueColor: Color = Color.White) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFF94A3B8),
            fontSize = 9.sp,
            maxLines = 1
        )
        Text(
            text = value,
            color = valueColor,
            fontFamily = TelemetryMonoFontFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
