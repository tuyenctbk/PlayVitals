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

data class HudSettings(
    val isHudMasterEnabled: Boolean = true,
    val visualStyle: HudVisualStyle = HudVisualStyle.CYBERPUNK_NEON,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val showFreeRam: Boolean = true,
    val showBatteryTemp: Boolean = true,
    val showBatteryLevel: Boolean = true,
    val showNetworkLatency: Boolean = true,
    val showScreenRefreshRate: Boolean = true,
    val backgroundOpacity: Float = 0.85f,
    val textSizeScale: Float = 1.0f,
    val warnLowRamThreshold: Int = 15, // Warning when Free RAM < 15%
    val warnHighTempThreshold: Float = 40.0f, // Warning when Battery Temp > 40°C
    val isAutoRefreshRateLimiterEnabled: Boolean = false,
    val lowBatteryRefreshRateThreshold: Int = 20, // Battery % limit trigger
    val limitedRefreshRateHz: Int = 60, // Target eco refresh rate
    val hudPositionX: Int = -1, // Persistent HUD screen position X
    val hudPositionY: Int = -1  // Persistent HUD screen position Y
)
