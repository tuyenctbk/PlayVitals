package com.example.system

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.model.HudSettings
import java.util.Locale

class PlayVitalsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_BOOST_NOW -> {
                try {
                    DeviceMonitor(context).optimizeBackgroundProcesses()
                } catch (_: Exception) {
                }
                updateAllWidgets(context)
            }
            ACTION_TOGGLE_GAME_MODE -> {
                val prefs = context.getSharedPreferences("game_mode_prefs", Context.MODE_PRIVATE)
                val next = !prefs.getBoolean("is_game_mode_enabled", false)
                prefs.edit().putBoolean("is_game_mode_enabled", next).apply()
                val manager = GameModeManager(context)
                if (next) {
                    if (prefs.getBoolean("clear_memory", true)) {
                        try {
                            DeviceMonitor(context).optimizeBackgroundProcesses()
                        } catch (_: Exception) {
                        }
                    }
                    if (prefs.getBoolean("do_not_disturb", false) && manager.isNotificationPolicyAccessGranted()) {
                        manager.enableDoNotDisturb()
                    }
                } else {
                    manager.restoreDoNotDisturb()
                }
                updateAllWidgets(context)
            }
        }
    }

    companion object {
        const val ACTION_BOOST_NOW = "com.soloprono.playvitals.action.WIDGET_BOOST_NOW"
        const val ACTION_TOGGLE_GAME_MODE = "com.soloprono.playvitals.action.WIDGET_TOGGLE_GAME_MODE"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, PlayVitalsWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val stats = try {
                DeviceMonitor(context).readCurrentStats(0)
            } catch (_: Exception) {
                LiveDeviceStats()
            }
            val hudPrefs = context.getSharedPreferences("hud_prefs", Context.MODE_PRIVATE)
            val hudSettings = HudSettings(
                warnLowRamThreshold = hudPrefs.getInt("warn_low_ram", 15),
                warnHighTempThreshold = hudPrefs.getFloat("warn_high_temp", 40.0f),
                warnHighPingThreshold = hudPrefs.getInt("warn_high_ping", 90)
            )
            val readiness = PreMatchReadiness.evaluate(stats, hudSettings)
            val gmPrefs = context.getSharedPreferences("game_mode_prefs", Context.MODE_PRIVATE)
            val isGameModeOn = gmPrefs.getBoolean("is_game_mode_enabled", false)
            val reflexPrefs = context.getSharedPreferences("reflex_prefs", Context.MODE_PRIVATE)
            val streakDays = reflexPrefs.getInt("warmup_streak_days", 0)

            val views = RemoteViews(context.packageName, R.layout.widget_playvitals)

            val scoreColor = when (readiness.grade) {
                ReadinessGrade.READY -> Color.parseColor("#00E676")
                ReadinessGrade.CAUTION -> Color.parseColor("#FFAB00")
                ReadinessGrade.NOT_READY -> Color.parseColor("#FF5252")
            }
            views.setTextViewText(R.id.widget_readiness_value, "${readiness.score}")
            views.setTextColor(R.id.widget_readiness_value, scoreColor)
            views.setTextViewText(
                R.id.widget_ram_value,
                if (stats.freeRamPercent > 0) "${stats.freeRamPercent}%" else context.getString(R.string.val_unavailable)
            )
            views.setTextViewText(
                R.id.widget_temp_value,
                if (stats.batteryTempC > 0f) String.format(Locale.getDefault(), "%.0f°C", stats.batteryTempC) else context.getString(R.string.val_unavailable)
            )
            views.setTextViewText(
                R.id.widget_streak_value,
                context.getString(R.string.widget_streak_value_fmt, streakDays)
            )
            views.setTextViewText(
                R.id.widget_mode_badge,
                context.getString(if (isGameModeOn) R.string.widget_mode_on else R.string.widget_mode_off)
            )
            views.setTextColor(
                R.id.widget_mode_badge,
                Color.parseColor(if (isGameModeOn) "#00E676" else "#94A3B8")
            )

            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

            val openIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val openPending = PendingIntent.getActivity(context, 101, openIntent, flags)
            views.setOnClickPendingIntent(R.id.widget_root, openPending)
            views.setOnClickPendingIntent(R.id.widget_open_button, openPending)

            val boostIntent = Intent(context, PlayVitalsWidgetProvider::class.java).apply {
                action = ACTION_BOOST_NOW
            }
            val boostPending = PendingIntent.getBroadcast(context, 102, boostIntent, flags)
            views.setOnClickPendingIntent(R.id.widget_boost_button, boostPending)

            val modeIntent = Intent(context, PlayVitalsWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_GAME_MODE
            }
            val modePending = PendingIntent.getBroadcast(context, 103, modeIntent, flags)
            views.setOnClickPendingIntent(R.id.widget_mode_badge, modePending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
