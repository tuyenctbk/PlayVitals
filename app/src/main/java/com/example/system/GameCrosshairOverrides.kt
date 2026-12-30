package com.example.system

import android.content.Context
import com.example.data.model.CrosshairColorPreset
import com.example.data.model.CrosshairStyle
import com.example.data.model.HudSettings
import org.json.JSONObject

data class GameCrosshairOverride(
    val enabled: Boolean? = null,
    val style: CrosshairStyle? = null,
    val colorHex: Long? = null
) {
    val hasAnyOverride: Boolean
        get() = enabled != null || style != null || colorHex != null
}

object GameCrosshairOverrides {

    fun resolve(global: HudSettings, override: GameCrosshairOverride?): HudSettings {
        if (override == null || !override.hasAnyOverride) return global
        return global.copy(
            isCrosshairEnabled = override.enabled ?: global.isCrosshairEnabled,
            crosshairStyle = override.style ?: global.crosshairStyle,
            crosshairColorHex = override.colorHex ?: global.crosshairColorHex
        )
    }

    fun toJsonObject(overrides: Map<String, GameCrosshairOverride>): JSONObject {
        val obj = JSONObject()
        overrides.toSortedMap().forEach { (pkg, item) ->
            if (pkg.isBlank() || !item.hasAnyOverride) return@forEach
            obj.put(
                pkg,
                JSONObject().apply {
                    item.enabled?.let { put("enabled", it) }
                    item.style?.let { put("style", it.name) }
                    item.colorHex?.let { put("colorHex", it) }
                }
            )
        }
        return obj
    }

    fun fromJsonObject(obj: JSONObject?): Map<String, GameCrosshairOverride> {
        if (obj == null) return emptyMap()
        val result = linkedMapOf<String, GameCrosshairOverride>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val pkg = keys.next().trim()
            if (pkg.isEmpty()) continue
            val itemObj = obj.optJSONObject(pkg) ?: continue
            val enabled = if (itemObj.has("enabled") && !itemObj.isNull("enabled")) {
                itemObj.optBoolean("enabled")
            } else {
                null
            }
            val style = itemObj.optString("style", "").takeIf { it.isNotBlank() }?.let { name ->
                CrosshairStyle.entries.firstOrNull { it.name == name }
            }
            val colorHex = if (itemObj.has("colorHex") && !itemObj.isNull("colorHex")) {
                val raw = itemObj.optLong("colorHex", 0L)
                raw.takeIf { it != 0L } ?: CrosshairColorPreset.NEON_GREEN.colorHex
            } else {
                null
            }
            val override = GameCrosshairOverride(enabled = enabled, style = style, colorHex = colorHex)
            if (override.hasAnyOverride) {
                result[pkg] = override
            }
        }
        return result
    }

    fun loadAll(context: Context): Map<String, GameCrosshairOverride> {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_OVERRIDES_JSON, null) ?: return emptyMap()
            fromJsonObject(JSONObject(raw))
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveAll(context: Context, overrides: Map<String, GameCrosshairOverride>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_OVERRIDES_JSON, toJsonObject(overrides).toString())
            .apply()
    }

    private const val PREFS_NAME = "game_crosshair_prefs"
    private const val KEY_OVERRIDES_JSON = "overrides_json"
}
