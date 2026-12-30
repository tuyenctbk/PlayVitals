package com.example.data.model

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class HudVisualStyle(
    @param:StringRes val displayNameRes: Int,
    @param:StringRes val descriptionRes: Int,
    val primaryColorHex: Long,
    val backgroundColorHex: Long,
    val borderColorHex: Long
) {
    CYBERPUNK_NEON(
        displayNameRes = R.string.hud_style_cyberpunk_name,
        descriptionRes = R.string.hud_style_cyberpunk_desc,
        primaryColorHex = 0xFF00E676,
        backgroundColorHex = 0xFF0D1117,
        borderColorHex = 0xFF00E676
    ),
    MINIMAL_DARK(
        displayNameRes = R.string.hud_style_minimal_name,
        descriptionRes = R.string.hud_style_minimal_desc,
        primaryColorHex = 0xFFE6E1E5,
        backgroundColorHex = 0xFF141218,
        borderColorHex = 0xFF49454F
    ),
    VELVET_PURPLE(
        displayNameRes = R.string.hud_style_velvet_name,
        descriptionRes = R.string.hud_style_velvet_desc,
        primaryColorHex = 0xFFD0BCFF,
        backgroundColorHex = 0xFF1A0B2E,
        borderColorHex = 0xFFD0BCFF
    ),
    GLASS_CYAN(
        displayNameRes = R.string.hud_style_cyan_name,
        descriptionRes = R.string.hud_style_cyan_desc,
        primaryColorHex = 0xFF00E5FF,
        backgroundColorHex = 0xFF0A192F,
        borderColorHex = 0xFF00E5FF
    ),
    AMBER_OVERDRIVE(
        displayNameRes = R.string.hud_style_amber_name,
        descriptionRes = R.string.hud_style_amber_desc,
        primaryColorHex = 0xFFFFAB00,
        backgroundColorHex = 0xFF231809,
        borderColorHex = 0xFFFFAB00
    );

    val primaryColor: Color get() = Color(primaryColorHex)
    val backgroundColor: Color get() = Color(backgroundColorHex)
    val borderColor: Color get() = Color(borderColorHex)
}

enum class CrosshairStyle(
    @param:StringRes val displayNameRes: Int
) {
    DOT(R.string.crosshair_style_dot),
    CROSS(R.string.crosshair_style_cross),
    CIRCLE_DOT(R.string.crosshair_style_circle_dot),
    CHEVRON(R.string.crosshair_style_chevron)
}

enum class CrosshairColorPreset(
    @param:StringRes val labelRes: Int,
    val colorHex: Long
) {
    NEON_GREEN(R.string.crosshair_color_green, 0xFF00E676),
    CYAN(R.string.crosshair_color_cyan, 0xFF00E5FF),
    RED(R.string.crosshair_color_red, 0xFFFF1744),
    AMBER(R.string.crosshair_color_amber, 0xFFFFAB00),
    WHITE(R.string.crosshair_color_white, 0xFFFFFFFF);

    val color: Color get() = Color(colorHex)
}

data class HudSettings(
    val isHudMasterEnabled: Boolean = true,
    val visualStyle: HudVisualStyle = HudVisualStyle.CYBERPUNK_NEON,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val showFreeRam: Boolean = true,
    val showBatteryTemp: Boolean = true,
    val showBatteryLevel: Boolean = true,
    val showNetworkLatency: Boolean = true,
    val showScreenRefreshRate: Boolean = true,
    val showFpsMeter: Boolean = true,
    val backgroundOpacity: Float = 0.85f,
    val textSizeScale: Float = 1.0f,
    val warnLowRamThreshold: Int = 15, // Warning when Free RAM < 15%
    val warnHighTempThreshold: Float = 40.0f, // Warning when Battery Temp > 40°C
    val warnHighPingThreshold: Int = 90, // Warning when Ping >= 90ms
    val isLiveHudAlertsEnabled: Boolean = true, // Show animated warning banner & border in floating HUD
    val isAutoRefreshRateLimiterEnabled: Boolean = false,
    val lowBatteryRefreshRateThreshold: Int = 20, // Battery % limit trigger
    val limitedRefreshRateHz: Int = 60, // Target eco refresh rate
    val hudPositionX: Int = -1, // Persistent HUD screen position X
    val hudPositionY: Int = -1, // Persistent HUD screen position Y
    val isCrosshairEnabled: Boolean = false,
    val crosshairStyle: CrosshairStyle = CrosshairStyle.CROSS,
    val crosshairColorHex: Long = CrosshairColorPreset.NEON_GREEN.colorHex,
    val crosshairSizeDp: Float = 26f,
    val crosshairOpacity: Float = 0.85f,
    val crosshairThicknessDp: Float = 2.0f,
    val breakReminderMinutes: Int = 0 // 0 = Off; presets: 30, 45, 60, 90
)
