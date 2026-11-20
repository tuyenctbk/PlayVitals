package com.example.ui.screens

import android.Manifest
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.HudSettings
import com.example.data.model.HudVisualStyle
import com.example.data.model.ThemeMode
import com.example.service.HudOverlayContent
import com.example.system.AiEngineMode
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
    val exportStatus by viewModel.exportStatusMessage.collectAsStateWithLifecycle()
    val aiConfig by viewModel.aiEngineConfig.collectAsStateWithLifecycle()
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
    var previewNotice by remember { mutableStateOf<String?>(null) }
    var showAiConfigDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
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
                }
            }
        }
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

    // Functional Local Telemetry Backup
    val sectionLocalBackup = @Composable {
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
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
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
                            text = stringResource(R.string.telemetry_backup_desc),
                            color = TextSecondary,
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                    }

                    Button(
                        onClick = { viewModel.exportFullLocalBackup(context) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HighDensityCardElevated,
                            contentColor = AdaptiveCyan
                        ),
                        shape = RoundedCornerShape(10.dp),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                            brush = SolidColor(AdaptiveCyan.copy(alpha = 0.55f))
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            .testTag("export_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_export),
                            fontFamily = DisplayFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                AnimatedVisibility(visible = exportStatus != null) {
                    Text(
                        text = exportStatus ?: "",
                        color = AdaptivePositive,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }

    val sectionLivePreview = @Composable {
        Column {
            Text(
                text = stringResource(R.string.live_hud_preview),
                color = TextSecondary,
                fontFamily = DisplayFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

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

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HudOverlayContent(
                        gameTitle = previewTitle,
                        freeRamPercent = liveStats.freeRamPercent,
                        freeRamGb = freeRamGbFormatted,
                        latencyMs = liveStats.networkLatencyMs,
                        refreshRateHz = if (ecoActive) hudSettings.limitedRefreshRateHz else liveStats.screenRefreshRateHz,
                        batteryTempC = liveStats.batteryTempC,
                        batteryLevel = liveStats.batteryLevel,
                        elapsedSeconds = 0L,
                        minRamPercent = liveStats.freeRamPercent,
                        peakTempC = liveStats.batteryTempC,
                        isMinimized = previewMinimized,
                        isEcoLimiterActive = ecoActive,
                        hudSettings = hudSettings,
                        onToggleMinimize = { previewMinimized = !previewMinimized },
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
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier
                        .size(44.dp)
                        .tvFocusHighlight(shape = CircleShape)
                        .testTag("hud_settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back_cd),
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.nav_hud_settings),
                    color = TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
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
                        sectionReadingsShown()
                        sectionAiEngine()
                        sectionLocalBackup()
                        sectionLivePreview()
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    sectionMasterSwitch()
                    sectionAutoLimiter()
                    sectionAppTheme()
                    sectionVisualStyle()
                    sectionBackgroundOpacity()
                    sectionReadingsShown()
                    sectionAlertThresholds()
                    sectionAiEngine()
                    sectionLocalBackup()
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
