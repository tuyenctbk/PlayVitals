package com.example.service

import android.content.Context
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.R
import com.example.system.DeviceMonitor
import com.example.system.GameModeManager
import com.example.system.PlayVitalsWidgetProvider

class PlayVitalsTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        val prefs = getSharedPreferences("game_mode_prefs", Context.MODE_PRIVATE)
        val currentlyEnabled = prefs.getBoolean("is_game_mode_enabled", false)
        val nextEnabled = !currentlyEnabled
        val clearMemory = prefs.getBoolean("clear_memory", true)
        val dndPref = prefs.getBoolean("do_not_disturb", false)

        prefs.edit().putBoolean("is_game_mode_enabled", nextEnabled).apply()

        val gameModeManager = GameModeManager(this)
        if (nextEnabled) {
            if (clearMemory) {
                try {
                    DeviceMonitor(this).optimizeBackgroundProcesses()
                } catch (_: Exception) {
                }
            }
            if (dndPref && gameModeManager.isNotificationPolicyAccessGranted()) {
                gameModeManager.enableDoNotDisturb()
            }
        } else {
            gameModeManager.restoreDoNotDisturb()
        }

        refreshTileState()
        PlayVitalsWidgetProvider.updateAllWidgets(this)
    }

    private fun refreshTileState() {
        val tile = qsTile ?: return
        val prefs = getSharedPreferences("game_mode_prefs", Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean("is_game_mode_enabled", false)
        tile.label = getString(R.string.qs_tile_label)
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(
                if (enabled) R.string.qs_tile_subtitle_on else R.string.qs_tile_subtitle_off
            )
        }
        tile.updateTile()
    }
}
