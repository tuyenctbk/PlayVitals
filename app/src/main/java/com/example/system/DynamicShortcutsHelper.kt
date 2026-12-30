package com.example.system

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.GameItem

object DynamicShortcutsHelper {

    const val EXTRA_LAUNCH_GAME_PKG = "EXTRA_LAUNCH_GAME_PKG"
    private const val MAX_SHORTCUTS = 3

    fun updateFavoriteGameShortcuts(
        context: Context,
        games: List<GameItem>,
        favoritePackages: Set<String>
    ) {
        try {
            val ranked = games
                .filter { it.isInLauncher }
                .sortedWith(
                    compareByDescending<GameItem> { it.packageName in favoritePackages }
                        .thenByDescending { it.lastPlayedTimestamp }
                        .thenByDescending { it.totalPlaytimeMillis }
                        .thenBy { it.displayName.lowercase() }
                )
                .take(MAX_SHORTCUTS)

            val shortcuts = ranked.map { game ->
                val intent = Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra(EXTRA_LAUNCH_GAME_PKG, game.packageName)
                }
                val shortLabel = game.displayName.take(24).ifBlank { context.getString(R.string.app_name) }
                ShortcutInfoCompat.Builder(context, "game_${game.packageName}")
                    .setShortLabel(shortLabel)
                    .setLongLabel(context.getString(R.string.shortcut_launch_fmt, shortLabel))
                    .setIcon(IconCompat.createWithResource(context, R.drawable.ic_qs_playvitals))
                    .setIntent(intent)
                    .build()
            }

            ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
        } catch (_: Exception) {
        }
    }
}
