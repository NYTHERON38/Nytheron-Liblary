package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

data class QuickLogWidgetSnapshot(
    val todayPages: Int,
    val dailyGoalPages: Int,
)

class NytheronQuickLogWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val snapshot = loadSnapshot(context)
        appWidgetIds.forEach { id ->
            appWidgetManager.updateAppWidget(id, buildRemoteViews(context, snapshot))
        }
    }

    companion object {
        private const val PREFS = "nytheron_quick_log_widget"
        private const val KEY_TODAY = "today_pages"
        private const val KEY_GOAL = "goal_pages"

        fun saveSnapshot(context: Context, todayPages: Int, dailyGoalPages: Int) {
            runCatching {
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putInt(KEY_TODAY, todayPages.coerceAtLeast(0))
                    .putInt(KEY_GOAL, dailyGoalPages.coerceAtLeast(1))
                    .apply()
            }
        }

        fun loadSnapshot(context: Context): QuickLogWidgetSnapshot {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return QuickLogWidgetSnapshot(
                todayPages = prefs.getInt(KEY_TODAY, 0),
                dailyGoalPages = prefs.getInt(KEY_GOAL, 25).coerceAtLeast(1),
            )
        }

        fun buildRemoteViews(
            context: Context,
            snapshot: QuickLogWidgetSnapshot = loadSnapshot(context),
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_nytheron_quick_log)
            views.setTextViewText(
                R.id.widget_quick_today_value,
                "Bugün ${snapshot.todayPages} / ${snapshot.dailyGoalPages} syf",
            )
            views.setTextViewText(
                R.id.widget_quick_log_cta,
                if (snapshot.todayPages >= snapshot.dailyGoalPages) "✓ Tamam" else "+ Sayfa Gir",
            )

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("nytheron_shortcut_action", "daily_checkin")
            }
            val pi = PendingIntent.getActivity(
                context,
                7705,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_quick_log_root, pi)
            views.setOnClickPendingIntent(R.id.widget_quick_log_cta, pi)
            return views
        }

        fun updateAllWidgets(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val comp = ComponentName(context, NytheronQuickLogWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(comp)
                if (ids.isNotEmpty()) {
                    val views = buildRemoteViews(context)
                    ids.forEach { manager.updateAppWidget(it, views) }
                }
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            return runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return false
                if (!manager.isRequestPinAppWidgetSupported) return false
                manager.requestPinAppWidget(ComponentName(context, NytheronQuickLogWidgetProvider::class.java), null, null)
            }.getOrDefault(false)
        }
    }
}
