package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.HudSettings
import com.example.data.model.HudVisualStyle
import com.example.data.model.ThemeMode
import com.example.ui.components.CrosshairSettingsSection
import com.example.service.HudOverlayContent
import com.example.system.AiEngineMode
import com.example.system.ExportReportHelper
import com.example.tipjar.TipJarBillingHelper
import com.example.tipjar.TipJarConfig
import com.example.tipjar.TipJarPromptManager
import com.example.tipjar.TipJarScreen
import com.example.ui.components.AiEngineConfigDialog
import com.example.ui.theme.*
import com.example.viewmodel.PlayVitalsViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HudSettingsScreen(
    viewModel: PlayVitalsViewModel,
    hudSettings: HudSettings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val liveStats by viewModel.liveStats.collectAsStateWithLifecycle()
    val selectedGame by viewModel.selectedGame.collectAsStateWithLifecycle()
    val allGames by viewModel.allInstalledGames.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val reflexScoreCount by viewModel.totalReflexScoreCount.collectAsStateWithLifecycle()
    val exportStatus by viewModel.exportStatusMessage.collectAsStateWithLifecycle()
    val pendingRestoreBundle by viewModel.pendingRestoreBundle.collectAsStateWithLifecycle()
    val isBackupBusy by viewModel.isBackupBusy.collectAsStateWithLifecycle()
    val aiConfig by viewModel.aiEngineConfig.collectAsStateWithLifecycle()
    val framePacingSnapshot by viewModel.framePacingSnapshot.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    var previewMinimized by remember { mutableStateOf(false) }
    var previewLocked by remember { mutableStateOf(false) }
    var previewSimulateAlert by remember { mutableStateOf(false) }
    var previewNotice by remember { mutableStateOf<String?>(null) }
    var showAiConfigDialog by remember { mutableStateOf(false) }
    var showTipJarDialog by remember { mutableStateOf(false) }
    var showTipThankYou by remember { mutableStateOf(false) }
    var tipJarError by remember { mutableStateOf<String?>(null) }
    val tipJarPromptManager = remember(context) { TipJarPromptManager(context) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.saveBackupToUri(context, uri)
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.prepareRestoreFromUri(context, uri)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayPermission = Settings.canDrawOverlays(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    hasNotificationPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val sectionMasterSwitch = @Composable {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DarkSurface)
                .border(1.dp, DarkBorder, RoundedCornerShape(14.dp))
                .clickable { viewModel.updateHudSettings { s -> s.copy(isHudMasterEnabled = !s.isHudMasterEnabled) } }
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.show_hud_playing),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.hud_master_desc),
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }

                Switch(
                    checked = hudSettings.isHudMasterEnabled,
                    onCheckedChange = { viewModel.updateHudSettings { s -> s.copy(isHudMasterEnabled = it) } },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = NeonGreen,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = DarkSurfaceElevated
                    ),
                    modifier = Modifier
                        .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                        .testTag("hud_master_switch")
                )
            }
        }
    }

    val sectionAutoLimiter = @Composable {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DarkSurface)
                .border(1.dp, DarkBorder, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(R.string.eco_refresh_limiter),
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.eco_limiter_desc),
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }

                    Switch(
                        checked = hudSettings.isAutoRefreshRateLimiterEnabled,
                        onCheckedChange = { viewModel.updateHudSettings { s -> s.copy(isAutoRefreshRateLimiterEnabled = it) } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = NeonGreen,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = DarkSurfaceElevated
                        ),
                        modifier = Modifier
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                            .testTag("auto_refresh_rate_limiter_switch")
                    )
                }

                AnimatedVisibility(
                    visible = hudSettings.isAutoRefreshRateLimiterEnabled,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = DarkBorder, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.low_battery_trigger),
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${hudSettings.lowBatteryRefreshRateThreshold}%",
                                color = AdaptivePositive,
                                fontFamily = TelemetryMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = hudSettings.lowBatteryRefreshRateThreshold.toFloat(),
                            onValueChange = { viewModel.updateHudSettings { s -> s.copy(lowBatteryRefreshRateThreshold = it.roundToInt()) } },
                            valueRange = 10f..40f,
                            steps = 5,
                            colors = SliderDefaults.colors(
                                thumbColor = AdaptivePositive,
                                activeTrackColor = AdaptivePositive,
                                inactiveTrackColor = DarkSurfaceElevated
                            ),
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
        }
    }

    val sectionAppTheme = @Composable {
        Column {
            Text(
                text = stringResource(R.string.app_theme_mode),
                color = AdaptiveCyan,
                fontFamily = DisplayFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.app_theme_desc),
                color = TextSecondary,
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    val isSelected = hudSettings.themeMode == mode
                    val borderColor by animateColorAsState(
                        targetValue = if (isSelected) AdaptivePositive else DarkBorder,
                        label = "theme_border"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .bounceClickScale(0.97f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) DarkSurfaceElevated else DarkSurface)
                            .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                            .clickable { viewModel.updateHudSettings { s -> s.copy(themeMode = mode) } }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(mode.shortNameRes),
                                color = if (isSelected) TextPrimary else TextSecondary,
                                fontFamily = DisplayFontFamily,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(mode.subNameRes),
                                color = if (isSelected) AdaptivePositive else TextTertiary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    val sectionVisualStyle = @Composable {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    tint = AdaptiveCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.hud_visual_style),
                    color = AdaptiveCyan,
                    fontFamily = DisplayFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.hud_visual_style_desc),
                color = TextSecondary,
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HudVisualStyle.entries.forEach { styleOption ->
                    val isSelected = hudSettings.visualStyle == styleOption
                    val activeBorder by animateColorAsState(
                        targetValue = if (isSelected) styleOption.primaryColor else DarkBorder,
                        label = "style_border"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounceClickScale(0.985f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) DarkSurfaceElevated else DarkSurface)
                            .border(if (isSelected) 1.5.dp else 1.dp, activeBorder, RoundedCornerShape(12.dp))
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                            .clickable { viewModel.updateHudSettings { s -> s.copy(visualStyle = styleOption) } }
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(styleOption.backgroundColor)
                                        .border(1.5.dp, styleOption.primaryColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(styleOption.primaryColor)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(
                                        text = stringResource(styleOption.displayNameRes),
                                        color = if (isSelected) TextPrimary else TextSecondary,
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(styleOption.descriptionRes),
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        lineHeight = 14.sp
                                    )
                                }
                            }

                            if (isSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.selected_cd),
                                    tint = styleOption.primaryColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val sectionBackgroundOpacity = @Composable {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.bg_opacity),
                    color = TextSecondary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "${(hudSettings.backgroundOpacity * 100).roundToInt()}%",
                    color = hudSettings.visualStyle.primaryColor,
                    fontFamily = TelemetryMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(0.3f, 0.5f, 0.75f, 0.9f, 1.0f).forEach { opacityVal ->
                    val label = "${(opacityVal * 100).toInt()}%"
                    val isCurrent = abs(hudSettings.backgroundOpacity - opacityVal) < 0.05f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isCurrent) hudSettings.visualStyle.primaryColor.copy(alpha = 0.18f) else DarkSurface)
                            .border(
                                1.dp,
                                if (isCurrent) hudSettings.visualStyle.primaryColor else DarkBorder,
                                RoundedCornerShape(8.dp)
                            )
                            .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                            .clickable { viewModel.updateHudSettings { s -> s.copy(backgroundOpacity = opacityVal) } },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isCurrent) hudSettings.visualStyle.primaryColor else TextSecondary,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Slider(
                value = hudSettings.backgroundOpacity,
                onValueChange = { viewModel.updateHudSettings { s -> s.copy(backgroundOpacity = it) } },
                valueRange = 0.2f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = hudSettings.visualStyle.primaryColor,
                    activeTrackColor = hudSettings.visualStyle.primaryColor,
                    inactiveTrackColor = DarkSurfaceElevated
                ),
                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.hud_text_size_label),
                    color = TextSecondary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "${(hudSettings.textSizeScale * 100).roundToInt()}%",
                    color = hudSettings.visualStyle.primaryColor,
                    fontFamily = TelemetryMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(0.85f, 1.0f, 1.15f, 1.3f).forEach { scaleVal ->
                    val label = "${(scaleVal * 100).roundToInt()}%"
                    val isCurrent = abs(hudSettings.textSizeScale - scaleVal) < 0.05f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isCurrent) hudSettings.visualStyle.primaryColor.copy(alpha = 0.18f) else DarkSurface)
                            .border(
                                1.dp,
                                if (isCurrent) hudSettings.visualStyle.primaryColor else DarkBorder,
                                RoundedCornerShape(8.dp)
                            )
                            .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                            .clickable { viewModel.updateHudSettings { s -> s.copy(textSizeScale = scaleVal) } }
                            .testTag("hud_text_scale_${(scaleVal * 100).roundToInt()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isCurrent) hudSettings.visualStyle.primaryColor else TextSecondary,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    val sectionReadingsShown = @Composable {
        Column {
            Text(
                text = stringResource(R.string.readings_shown_hud),
                color = TextSecondary,
                fontFamily = DisplayFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HudReadingCheckbox(
                    title = stringResource(R.string.free_ram),
                    checked = hudSettings.showFreeRam,
                    onCheckedChange = { viewModel.updateHudSettings { s -> s.copy(showFreeRam = it) } }
                )
                HudReadingCheckbox(
                    title = stringResource(R.string.battery_temp),
                    checked = hudSettings.showBatteryTemp,
                    onCheckedChange = { viewModel.updateHudSettings { s -> s.copy(showBatteryTemp = it) } }
                )
                HudReadingCheckbox(
                    title = stringResource(R.string.battery_level_label),
                    checked = hudSettings.showBatteryLevel,
                    onCheckedChange = { viewModel.updateHudSettings { s -> s.copy(showBatteryLevel = it) } }
                )
                HudReadingCheckbox(
                    title = stringResource(R.string.network_latency_label),
                    checked = hudSettings.showNetworkLatency,
                    onCheckedChange = { viewModel.updateHudSettings { s -> s.copy(showNetworkLatency = it) } }
                )
                HudReadingCheckbox(
                    title = stringResource(R.string.screen_refresh_rate_label),
                    checked = hudSettings.showScreenRefreshRate,
                    onCheckedChange = { viewModel.updateHudSettings { s -> s.copy(showScreenRefreshRate = it) } }
                )
                HudReadingCheckbox(
                    title = stringResource(R.string.hud_fps_jank_label),
                    checked = hudSettings.showFpsMeter,
                    onCheckedChange = { viewModel.updateHudSettings { s -> s.copy(showFpsMeter = it) } }
                )
            }
        }
    }

    // Now interactive! Users can actually customize Low RAM & High Temp alert thresholds
    val sectionAlertThresholds = @Composable {
        Column {
            Text(
                text = stringResource(R.string.alert_thresholds_title),
                color = AdaptivePositive,
                fontFamily = DisplayFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.alert_thresholds_desc),
                color = TextSecondary,
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(DarkSurface)
                    .border(1.dp, DarkBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = stringResource(R.string.hud_live_alerts_toggle),
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.hud_live_alerts_desc),
                                color = TextSecondary,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp
                            )
                        }
                        Switch(
                            checked = hudSettings.isLiveHudAlertsEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.updateHudSettings { s -> s.copy(isLiveHudAlertsEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = CriticalRed,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = DarkSurfaceElevated
                            ),
                            modifier = Modifier
                                .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                                .testTag("hud_live_alerts_switch")
                        )
                    }

                    HorizontalDivider(color = DarkBorder, thickness = 1.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.low_free_ram_alert),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "< ${hudSettings.warnLowRamThreshold}%",
                            color = WarningAmber,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = hudSettings.warnLowRamThreshold.toFloat(),
                        onValueChange = { viewModel.updateHudSettings { s -> s.copy(warnLowRamThreshold = it.roundToInt()) } },
                        valueRange = 10f..35f,
                        steps = 4,
                        colors = SliderDefaults.colors(
                            thumbColor = WarningAmber,
                            activeTrackColor = WarningAmber,
                            inactiveTrackColor = DarkSurfaceElevated
                        )
                    )

                    HorizontalDivider(color = DarkBorder, thickness = 1.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.high_battery_temp_alert),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "> ${String.format(Locale.getDefault(), "%.0f°C", hudSettings.warnHighTempThreshold)}",
                            color = CriticalRed,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = hudSettings.warnHighTempThreshold,
                        onValueChange = { viewModel.updateHudSettings { s -> s.copy(warnHighTempThreshold = it.roundToInt().toFloat()) } },
                        valueRange = 35f..48f,
                        steps = 12,
                        colors = SliderDefaults.colors(
                            thumbColor = CriticalRed,
                            activeTrackColor = CriticalRed,
                            inactiveTrackColor = DarkSurfaceElevated
                        )
                    )

                    HorizontalDivider(color = DarkBorder, thickness = 1.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.hud_ping_spike_alert),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = ">= ${hudSettings.warnHighPingThreshold}ms",
                            color = CriticalRed,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = hudSettings.warnHighPingThreshold.toFloat(),
                        onValueChange = {
                            val snapped = ((it / 10f).roundToInt() * 10).coerceIn(50, 180)
                            viewModel.updateHudSettings { s -> s.copy(warnHighPingThreshold = snapped) }
                        },
                        valueRange = 50f..180f,
                        steps = 12,
                        colors = SliderDefaults.colors(
                            thumbColor = CriticalRed,
                            activeTrackColor = CriticalRed,
                            inactiveTrackColor = DarkSurfaceElevated
                        )
                    )

                    HorizontalDivider(color = DarkBorder, thickness = 1.dp)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.break_reminder_label),
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (hudSettings.breakReminderMinutes <= 0) {
                                    stringResource(R.string.break_reminder_off)
                                } else {
                                    stringResource(R.string.break_reminder_mins_fmt, hudSettings.breakReminderMinutes)
                                },
                                color = AdaptiveCyan,
                                fontFamily = TelemetryMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = stringResource(R.string.break_reminder_desc),
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            com.example.system.BreakReminderHelper.PRESET_MINUTES.forEach { minutes ->
                                val selected = hudSettings.breakReminderMinutes == minutes
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (selected) AdaptiveCyan.copy(alpha = 0.16f) else DarkSurface)
                                        .border(1.dp, if (selected) AdaptiveCyan else DarkBorder, RoundedCornerShape(9.dp))
                                        .tvFocusHighlight(shape = RoundedCornerShape(9.dp))
                                        .clickable {
                                            viewModel.updateHudSettings { s -> s.copy(breakReminderMinutes = minutes) }
                                        }
                                        .padding(vertical = 8.dp)
                                        .testTag("break_reminder_${minutes}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (minutes == 0) {
                                            stringResource(R.string.break_reminder_off)
                                        } else {
                                            stringResource(R.string.break_reminder_mins_fmt, minutes)
                                        },
                                        color = if (selected) AdaptiveCyan else TextSecondary,
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val sectionCrosshair = @Composable {
        CrosshairSettingsSection(
            hudSettings = hudSettings,
            onUpdate = { updater -> viewModel.updateHudSettings(updater) }
        )
    }

    val sectionAiEngine = @Composable {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(HighDensityCard)
                .border(1.dp, AdaptiveCyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(AdaptiveCyan.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = AdaptiveCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.ai_coach_byok_title),
                            color = AdaptiveCyan,
                            fontFamily = DisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (aiConfig.mode == AiEngineMode.BYOK_GEMINI && aiConfig.hasUsableKey) {
                                stringResource(R.string.ai_byok_saved_fmt, stringResource(aiConfig.modelTier.displayNameRes))
                            } else {
                                stringResource(R.string.ai_local_free_offline)
                            },
                            color = TextSecondary,
                            fontSize = 10.5.sp
                        )
                    }
                }

                Button(
                    onClick = { showAiConfigDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HighDensityCardElevated,
                        contentColor = AdaptiveCyan
                    ),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AdaptiveCyan.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("settings_configure_ai_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.btn_setup),
                        fontFamily = DisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Local-First JSON Backup & Restore (Zero-Permission SAF)
    val sectionLocalBackup = @Composable {
        val configuredProfilesCount = remember(allGames) { allGames.count { it.hasCustomProfile } }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(HighDensityCard)
                .border(1.dp, HighDensityBorder, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = stringResource(R.string.telemetry_backup_title),
                            color = AdaptiveCyan,
                            fontFamily = DisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = stringResource(R.string.telemetry_backup_restore_desc),
                            color = TextSecondary,
                            fontSize = 10.5.sp,
                            lineHeight = 15.sp
                        )
                    }

                    IconButton(
                        onClick = { viewModel.exportFullLocalBackup(context) },
                        enabled = !isBackupBusy,
                        modifier = Modifier
                            .tvFocusHighlight(shape = CircleShape)
                            .testTag("share_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = stringResource(R.string.btn_share_backup_cd),
                            tint = AdaptiveCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Local Vault Counters
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(HighDensityCardElevated)
                        .border(1.dp, HighDensityBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    VaultCountChip(
                        value = "${allGames.size}",
                        label = stringResource(R.string.backup_count_games)
                    )
                    VaultCountChip(
                        value = "$configuredProfilesCount",
                        label = stringResource(R.string.backup_count_profiles)
                    )
                    VaultCountChip(
                        value = "${allSessions.size}",
                        label = stringResource(R.string.backup_count_sessions)
                    )
                    VaultCountChip(
                        value = "$reflexScoreCount",
                        label = stringResource(R.string.backup_count_reflex)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { createBackupLauncher.launch(ExportReportHelper.defaultBackupFileName()) },
                        enabled = !isBackupBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HighDensityCardElevated,
                            contentColor = AdaptiveCyan
                        ),
                        shape = RoundedCornerShape(10.dp),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                            brush = SolidColor(AdaptiveCyan.copy(alpha = 0.55f))
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            .testTag("export_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_save_json),
                            fontFamily = DisplayFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = { openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        enabled = !isBackupBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdaptivePositive.copy(alpha = 0.14f),
                            contentColor = AdaptivePositive
                        ),
                        shape = RoundedCornerShape(10.dp),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                            brush = SolidColor(AdaptivePositive.copy(alpha = 0.55f))
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            .testTag("restore_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_restore_json),
                            fontFamily = DisplayFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                AnimatedVisibility(visible = exportStatus != null) {
                    Text(
                        text = exportStatus ?: "",
                        color = AdaptivePositive,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }
        }
    }

    val appName = stringResource(R.string.app_name)
    val sectionTipJar = @Composable {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .bounceClickScale(0.985f)
                .clip(RoundedCornerShape(14.dp))
                .background(HighDensityCard)
                .border(1.dp, AdaptivePositive.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                .clickable {
                    tipJarError = null
                    showTipJarDialog = true
                }
                .padding(14.dp)
                .testTag("settings_tip_jar_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(AdaptivePositive.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = AdaptivePositive,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.tip_jar_title),
                            color = AdaptivePositive,
                            fontFamily = DisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.tip_jar_header, appName),
                            color = TextSecondary,
                            fontSize = 10.5.sp
                        )
                    }
                }

                Button(
                    onClick = {
                        tipJarError = null
                        showTipJarDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdaptivePositive.copy(alpha = 0.14f),
                        contentColor = AdaptivePositive
                    ),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AdaptivePositive.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("settings_open_tip_jar_button")
                ) {
                    Text(
                        text = stringResource(R.string.tip_jar_btn_tip),
                        fontFamily = DisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    val sectionLivePreview = @Composable {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.live_hud_preview),
                    color = TextSecondary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (previewSimulateAlert) CriticalRed.copy(alpha = 0.18f)
                            else DarkSurface
                        )
                        .border(
                            1.dp,
                            if (previewSimulateAlert) CriticalRed else DarkBorder,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { previewSimulateAlert = !previewSimulateAlert }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("hud_preview_alert_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(
                            if (previewSimulateAlert) R.string.hud_preview_normal else R.string.hud_preview_test_alert
                        ),
                        color = if (previewSimulateAlert) CriticalRed else AdaptiveCyan,
                        fontFamily = DisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(DarkSurface)
                    .border(1.dp, DarkBorder, RoundedCornerShape(14.dp))
                    .padding(16.dp)
            ) {
                val previewTitle = selectedGame?.displayName ?: stringResource(R.string.preview_title_default)
                val freeRamGbFormatted = if (liveStats.freeRamBytes > 0L) {
                    stringResource(
                        R.string.unit_gb_fmt,
                        String.format(Locale.getDefault(), "%.1f", liveStats.freeRamBytes / (1024.0 * 1024.0 * 1024.0))
                    )
                } else {
                    stringResource(R.string.val_unavailable)
                }
                val ecoActive = hudSettings.isAutoRefreshRateLimiterEnabled &&
                    liveStats.batteryLevel in 1..hudSettings.lowBatteryRefreshRateThreshold
                val previewLatency = if (previewSimulateAlert) hudSettings.warnHighPingThreshold + 32 else liveStats.networkLatencyMs
                val previewTemp = if (previewSimulateAlert) hudSettings.warnHighTempThreshold + 2.5f else liveStats.batteryTempC

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HudOverlayContent(
                        gameTitle = previewTitle,
                        freeRamPercent = liveStats.freeRamPercent,
                        freeRamGb = freeRamGbFormatted,
                        latencyMs = previewLatency,
                        refreshRateHz = if (ecoActive) hudSettings.limitedRefreshRateHz else liveStats.screenRefreshRateHz,
                        batteryTempC = previewTemp,
                        batteryLevel = liveStats.batteryLevel,
                        elapsedSeconds = 0L,
                        minRamPercent = liveStats.freeRamPercent,
                        peakTempC = previewTemp,
                        isMinimized = previewMinimized,
                        isLocked = previewLocked,
                        isEcoLimiterActive = ecoActive,
                        hudSettings = hudSettings,
                        framePacingSnapshot = framePacingSnapshot,
                        onToggleMinimize = { previewMinimized = !previewMinimized },
                        onToggleLock = { previewLocked = !previewLocked },
                        onFinish = {
                            scope.launch {
                                previewNotice = context.getString(R.string.preview_finish_notice)
                                delay(2800)
                                previewNotice = null
                            }
                        },
                        onDrag = { _, _ -> }
                    )
                    AnimatedVisibility(visible = previewNotice != null) {
                        Text(
                            text = previewNotice ?: "",
                            color = AdaptiveCyan,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(DarkCanvas)
    ) {
        val isWide = maxWidth >= 720.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // Top Bar (Top-level Settings Tab)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = AdaptiveCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.nav_hud_settings),
                    color = TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Overlay Permission Banner
            AnimatedVisibility(visible = !hasOverlayPermission) {
                Column {
                    PermissionActionBanner(
                        icon = Icons.Default.Warning,
                        accent = WarningAmber,
                        title = stringResource(R.string.overlay_perm_title),
                        description = stringResource(R.string.overlay_perm_desc),
                        buttonText = stringResource(R.string.btn_grant_permission),
                        onClick = {
                            try {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                try {
                                    context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                                } catch (_: Exception) {
                                    try {
                                        context.startActivity(
                                            Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.parse("package:${context.packageName}")
                                            )
                                        )
                                    } catch (_: Exception) {
                                    }
                                }
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            // Android 13+ Notification Permission Banner for Foreground HUD Service
            AnimatedVisibility(visible = !hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Column {
                    PermissionActionBanner(
                        icon = Icons.Default.NotificationsActive,
                        accent = NeonCyan,
                        title = stringResource(R.string.notif_perm_title),
                        description = stringResource(R.string.notif_perm_desc),
                        buttonText = stringResource(R.string.btn_allow),
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1.2f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        sectionMasterSwitch()
                        sectionAutoLimiter()
                        sectionAppTheme()
                        sectionBackgroundOpacity()
                        sectionAlertThresholds()
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        sectionVisualStyle()
                        sectionCrosshair()
                        sectionReadingsShown()
                        sectionAiEngine()
                        sectionLocalBackup()
                        sectionTipJar()
                        sectionLivePreview()
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    sectionMasterSwitch()
                    sectionAutoLimiter()
                    sectionAppTheme()
                    sectionVisualStyle()
                    sectionCrosshair()
                    sectionBackgroundOpacity()
                    sectionReadingsShown()
                    sectionAlertThresholds()
                    sectionAiEngine()
                    sectionLocalBackup()
                    sectionTipJar()
                    sectionLivePreview()
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showAiConfigDialog) {
        AiEngineConfigDialog(
            viewModel = viewModel,
            onDismiss = { showAiConfigDialog = false }
        )
    }

    if (showTipJarDialog) {
        val billingHelper = remember(context) {
            TipJarBillingHelper(
                context = context,
                onTipCompleted = {
                    tipJarPromptManager.markUserTipped()
                    showTipJarDialog = false
                    showTipThankYou = true
                },
                onError = { msg ->
                    tipJarError = msg
                }
            )
        }
        DisposableEffect(billingHelper) {
            billingHelper.startConnection()
            onDispose { billingHelper.endConnection() }
        }
        val tipProducts by billingHelper.products.collectAsStateWithLifecycle()
        val billingAvailable by billingHelper.isAvailable.collectAsStateWithLifecycle()

        Dialog(onDismissRequest = { showTipJarDialog = false }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = DarkCanvas,
                border = BorderStroke(1.dp, HighDensityBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tip_jar_dialog")
            ) {
                Column {
                    TipJarScreen(
                        config = TipJarConfig(appName = appName),
                        products = tipProducts,
                        isBillingAvailable = billingAvailable && tipJarError == null,
                        onSelectTip = { product ->
                            val activity = context as? Activity
                            if (activity != null) {
                                billingHelper.launchTipFlow(activity, product)
                            }
                        },
                        onDismiss = { showTipJarDialog = false }
                    )
                }
            }
        }
    }

    if (showTipThankYou) {
        AlertDialog(
            onDismissRequest = { showTipThankYou = false },
            containerColor = DarkSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.tip_jar_thank_you_title),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.tip_jar_thank_you_desc, appName),
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { showTipThankYou = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonGreen,
                        contentColor = Color(0xFF003816)
                    )
                ) {
                    Text(
                        text = stringResource(android.R.string.ok),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }

    pendingRestoreBundle?.let { bundle ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissPendingRestore() },
            containerColor = DarkSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.restore_confirm_title),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.restore_confirm_body_fmt,
                        bundle.games.size,
                        bundle.sessions.size,
                        bundle.reflexScores.size
                    ),
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmRestoreBackup(context) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonGreen,
                        contentColor = Color(0xFF003816)
                    ),
                    modifier = Modifier.testTag("confirm_restore_button")
                ) {
                    Text(
                        text = stringResource(R.string.btn_restore_now),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissPendingRestore() }) {
                    Text(
                        text = stringResource(R.string.btn_cancel),
                        color = TextSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun VaultCountChip(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = TextPrimary,
            fontFamily = TelemetryMonoFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            color = TextTertiary,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PermissionActionBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    title: String,
    description: String,
    buttonText: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    color = accent,
                    fontFamily = DisplayFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                color = TextPrimary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(34.dp)
                    .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
            ) {
                Text(buttonText, fontFamily = DisplayFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HudReadingCheckbox(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(DarkSurface)
            .border(1.dp, DarkBorder, RoundedCornerShape(10.dp))
            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = NeonGreen,
                checkmarkColor = Color(0xFF003816),
                uncheckedColor = TextSecondary
            ),
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
