package com.example.data.model

import androidx.annotation.StringRes
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.R

enum class GameProfilePreset(
    @param:StringRes val displayNameRes: Int,
    @param:StringRes val descRes: Int
) {
    GLOBAL_DEFAULT(
        displayNameRes = R.string.preset_global_name,
        descRes = R.string.preset_global_desc
    ),
    COMPETITIVE(
        displayNameRes = R.string.preset_competitive_name,
        descRes = R.string.preset_competitive_desc
    ),
    BATTERY_SAVER(
        displayNameRes = R.string.preset_battery_name,
        descRes = R.string.preset_battery_desc
    ),
    STREAM_MINIMAL(
        displayNameRes = R.string.preset_stream_name,
        descRes = R.string.preset_stream_desc
    ),
    CUSTOM(
        displayNameRes = R.string.preset_custom_name,
        descRes = R.string.preset_custom_desc
    );

    companion object {
        fun fromName(name: String?): GameProfilePreset {
            return entries.firstOrNull { it.name == name } ?: GLOBAL_DEFAULT
        }
    }
}

data class ResolvedGameProfile(
    val preset: GameProfilePreset,
    val effectiveHudSettings: HudSettings,
    val startHudMinimized: Boolean,
    val clearRamOnLaunch: Boolean,
    val enableDndOnLaunch: Boolean,
    val keepScreenAwake: Boolean
)

@Entity(tableName = "games")
data class GameItem(
    @PrimaryKey val packageName: String,
    val title: String,
    val customName: String? = null,
    val isAutoDetected: Boolean = false,
    val isInLauncher: Boolean = true,
    val iconPresetIndex: Int = 0,
    val totalPlaytimeMillis: Long = 0L,
    val sessionCount: Int = 0,
    val lastPlayedTimestamp: Long = 0L,
    val minRamRecorded: Int = 0,
    val peakTempRecorded: Float = 0f,
    val avgLatencyRecorded: Int = 0,
    val screenRefreshRate: Int = 0,
    val isHudEnabled: Boolean = true,
    val tagsCsv: String = "",
    val profilePreset: String = GameProfilePreset.GLOBAL_DEFAULT.name,
    val customHudStyle: String? = null,
    val hudStartMinimized: Boolean = false,
    val clearRamOnLaunch: Boolean? = null,
    val dndOnLaunch: Boolean? = null,
    val keepScreenAwake: Boolean? = null
) {
    val displayName: String
        get() = customName?.takeIf { it.isNotBlank() } ?: title

    val totalPlaytimeMinutes: Long
        get() = totalPlaytimeMillis / (1000L * 60L)

    val isFavorite: Boolean
        get() = sessionCount > 0 || totalPlaytimeMillis > 0

    val tagList: List<String>
        get() = tagsCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    val resolvedPreset: GameProfilePreset
        get() = GameProfilePreset.fromName(profilePreset)

    val hasCustomProfile: Boolean
        get() = resolvedPreset != GameProfilePreset.GLOBAL_DEFAULT

    fun resolveProfile(
        globalHud: HudSettings,
        globalGameModeEnabled: Boolean,
        globalClearRam: Boolean,
        globalDnd: Boolean,
        globalKeepAwake: Boolean
    ): ResolvedGameProfile {
        val preset = resolvedPreset
        return when (preset) {
            GameProfilePreset.GLOBAL_DEFAULT -> ResolvedGameProfile(
                preset = preset,
                effectiveHudSettings = globalHud,
                startHudMinimized = false,
                clearRamOnLaunch = globalGameModeEnabled && globalClearRam,
                enableDndOnLaunch = globalGameModeEnabled && globalDnd,
                keepScreenAwake = globalGameModeEnabled && globalKeepAwake
            )
            GameProfilePreset.COMPETITIVE -> ResolvedGameProfile(
                preset = preset,
                effectiveHudSettings = globalHud.copy(
                    visualStyle = HudVisualStyle.CYBERPUNK_NEON,
                    backgroundOpacity = 0.88f,
                    isAutoRefreshRateLimiterEnabled = false
                ),
                startHudMinimized = false,
                clearRamOnLaunch = true,
                enableDndOnLaunch = true,
                keepScreenAwake = true
            )
            GameProfilePreset.BATTERY_SAVER -> ResolvedGameProfile(
                preset = preset,
                effectiveHudSettings = globalHud.copy(
                    visualStyle = HudVisualStyle.MINIMAL_DARK,
                    backgroundOpacity = 0.72f,
                    isAutoRefreshRateLimiterEnabled = true
                ),
                startHudMinimized = true,
                clearRamOnLaunch = true,
                enableDndOnLaunch = false,
                keepScreenAwake = false
            )
            GameProfilePreset.STREAM_MINIMAL -> ResolvedGameProfile(
                preset = preset,
                effectiveHudSettings = globalHud.copy(
                    visualStyle = HudVisualStyle.GLASS_CYAN,
                    backgroundOpacity = 0.78f
                ),
                startHudMinimized = true,
                clearRamOnLaunch = true,
                enableDndOnLaunch = true,
                keepScreenAwake = true
            )
            GameProfilePreset.CUSTOM -> {
                val styleOverride = HudVisualStyle.entries.firstOrNull { it.name == customHudStyle }
                ResolvedGameProfile(
                    preset = preset,
                    effectiveHudSettings = globalHud.copy(
                        visualStyle = styleOverride ?: globalHud.visualStyle
                    ),
                    startHudMinimized = hudStartMinimized,
                    clearRamOnLaunch = clearRamOnLaunch ?: (globalGameModeEnabled && globalClearRam),
                    enableDndOnLaunch = dndOnLaunch ?: (globalGameModeEnabled && globalDnd),
                    keepScreenAwake = keepScreenAwake ?: (globalGameModeEnabled && globalKeepAwake)
                )
            }
        }
    }
}
