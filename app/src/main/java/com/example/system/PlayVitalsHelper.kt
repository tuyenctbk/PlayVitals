package com.example.system

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.data.model.GameItem

class PlayVitalsHelper(private val context: Context) {

    companion object {
        private const val CATEGORY_GAME = "android.intent.category.GAME"
    }

    private val packageManager: PackageManager = context.packageManager

    fun scanInstalledGames(): List<GameItem> {
        return getAllInstalledLaunchableApps().filter { it.isAutoDetected }
    }

    fun getAllInstalledLaunchableApps(): List<GameItem> {
        // Query CATEGORY_GAME first so apps declaring the game intent category
        // are never mistakenly marked non-game by an earlier CATEGORY_LAUNCHER pass.
        val categories = listOf(
            CATEGORY_GAME,
            Intent.CATEGORY_LAUNCHER,
            Intent.CATEGORY_LEANBACK_LAUNCHER
        )

        val myPackage = context.packageName
        val discovered = LinkedHashMap<String, GameItem>()

        for (category in categories) {
            val intent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(category)
            }
            val resolveInfos = try {
                packageManager.queryIntentActivities(intent, 0)
            } catch (_: Exception) {
                emptyList()
            }

            for (ri in resolveInfos) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg == myPackage) continue

                val existing = discovered[pkg]
                val isCategoryGame = category == CATEGORY_GAME
                if (existing != null) {
                    if (isCategoryGame && !existing.isAutoDetected) {
                        discovered[pkg] = existing.copy(isAutoDetected = true, isInLauncher = true)
                    }
                    continue
                }

                val label = ri.loadLabel(packageManager)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                val isGame = try {
                    val appInfo = packageManager.getApplicationInfo(pkg, 0)
                    isApplicationGame(appInfo) || isCategoryGame
                } catch (_: Exception) {
                    isCategoryGame
                }

                discovered[pkg] = GameItem(
                    packageName = pkg,
                    title = label,
                    isAutoDetected = isGame,
                    isInLauncher = isGame,
                    iconPresetIndex = (pkg.hashCode() % 6).let { if (it < 0) it + 6 else it }
                )
            }
        }

        return discovered.values.sortedWith(
            compareByDescending<GameItem> { it.isAutoDetected }
                .thenBy { it.displayName.lowercase() }
        )
    }

    private fun isApplicationGame(app: ApplicationInfo): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            app.category == ApplicationInfo.CATEGORY_GAME
        } else {
            @Suppress("DEPRECATION")
            (app.flags and ApplicationInfo.FLAG_IS_GAME) != 0
        }
    }

    fun launchGame(packageName: String): Boolean {
        return try {
            val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
                ?: packageManager.getLeanbackLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }
}
