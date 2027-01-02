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

data class WeeklyRankWidgetSnapshot(
    val rankTitle: String,
    val totalXp: Int,
    val monthlyPages: Int,
    val yearlyBooks: Int,
    val last7DaysActiveMask: String, // 7 chars of '1'/'0'
)

class NytheronWeeklyRankWidgetProvider : AppWidgetProvider() {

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
        private const val PREFS = "nytheron_weekly_rank_widget"
        private const val KEY_RANK = "rank"
        private const val KEY_XP = "xp"
        private const val KEY_MONTH_PAGES = "month_pages"
        private const val KEY_YEAR_BOOKS = "year_books"
        private const val KEY_WEEK_MASK = "week_mask"

        fun saveSnapshot(
            context: Context,
            rankTitle: String,
            totalXp: Int,
            monthlyPages: Int,
            yearlyBooks: Int,
            last7DaysActive: List<Boolean>,
        ) {
            runCatching {
                val mask = last7DaysActive.takeLast(7).joinToString("") { if (it) "1" else "0" }.padStart(7, '0')
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_RANK, rankTitle.ifBlank { "Çırak Okur" })
                    .putInt(KEY_XP, totalXp.coerceAtLeast(0))
                    .putInt(KEY_MONTH_PAGES, monthlyPages.coerceAtLeast(0))
                    .putInt(KEY_YEAR_BOOKS, yearlyBooks.coerceAtLeast(0))
                    .putString(KEY_WEEK_MASK, mask)
                    .apply()
            }
        }

        fun loadSnapshot(context: Context): WeeklyRankWidgetSnapshot {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return WeeklyRankWidgetSnapshot(
                rankTitle = prefs.getString(KEY_RANK, "Çırak Okur").orEmpty().ifBlank { "Çırak Okur" },
                totalXp = prefs.getInt(KEY_XP, 0),
                monthlyPages = prefs.getInt(KEY_MONTH_PAGES, 0),
                yearlyBooks = prefs.getInt(KEY_YEAR_BOOKS, 0),
                last7DaysActiveMask = prefs.getString(KEY_WEEK_MASK, "0000000").orEmpty().padStart(7, '0'),
            )
        }

        fun buildRemoteViews(
            context: Context,
            snapshot: WeeklyRankWidgetSnapshot = loadSnapshot(context),
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_nytheron_weekly_rank)
            views.setTextViewText(R.id.widget_rank_title, snapshot.rankTitle)
            views.setTextViewText(R.id.widget_rank_xp_pill, "${snapshot.totalXp} XP")
            views.setTextViewText(
                R.id.widget_rank_metrics,
                "Bu ay ${snapshot.monthlyPages} syf • Bu yıl ${snapshot.yearlyBooks} kitap",
            )
            val dots = snapshot.last7DaysActiveMask.takeLast(7).map { if (it == '1') "●" else "○" }.joinToString(" ")
            views.setTextViewText(R.id.widget_rank_week_dots, "SON 7 GÜN: $dots")

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context,
                7704,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_rank_root, pi)
            return views
        }

        fun updateAllWidgets(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val comp = ComponentName(context, NytheronWeeklyRankWidgetProvider::class.java)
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
                manager.requestPinAppWidget(ComponentName(context, NytheronWeeklyRankWidgetProvider::class.java), null, null)
            }.getOrDefault(false)
        }
    }
}
