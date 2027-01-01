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
import com.example.notifications.ReadingReminderScheduler
import com.example.notifications.StreakWidgetSnapshot

/**
 * Minimalist, modern home screen widget displaying the reader's live streak,
 * LEGENDARY status, and today's reading goal progress with one-tap launch into Nytheron Library.
 */
class NytheronStreakWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val snapshot = ReadingReminderScheduler.loadLiveStreakSnapshot(context)
        appWidgetIds.forEach { widgetId ->
            appWidgetManager.updateAppWidget(widgetId, buildRemoteViews(context, snapshot))
        }
    }

    companion object {
        fun buildRemoteViews(
            context: Context,
            snapshot: StreakWidgetSnapshot = ReadingReminderScheduler.loadLiveStreakSnapshot(context),
        ): RemoteViews {
            val todayIso = ReadingReminderScheduler.todayIso()
            val completedToday = snapshot.isCompletedForDate(todayIso)
            val pagesToday = if (snapshot.lastSyncedDateIso == todayIso) snapshot.todayPages else 0
            val progressPct = snapshot.progressPercentForDate(todayIso)
            val remainingPages = snapshot.remainingPagesForDate(todayIso)

            val views = RemoteViews(context.packageName, R.layout.widget_nytheron_streak)

            val streakHeadline = when {
                snapshot.isLegendary || snapshot.currentStreak >= 1000 ->
                    "LEGENDARY • ${snapshot.currentStreak} Gün"
                snapshot.currentStreak > 0 ->
                    "${snapshot.currentStreak} Gün Seri"
                else ->
                    "Yeni Seri Başlat"
            }

            val statusPill = when {
                snapshot.isLegendary || snapshot.currentStreak >= 1000 -> "LEGENDARY"
                completedToday -> "Tamamlandı"
                snapshot.currentStreak > 0 -> "Seri Riskte"
                else -> "Hazır"
            }

            val pillTextColor = when {
                snapshot.isLegendary || snapshot.currentStreak >= 1000 -> 0xFFFFD700.toInt()
                completedToday -> 0xFF34D399.toInt()
                snapshot.currentStreak > 0 -> 0xFFFB923C.toInt()
                else -> 0xFFE2E8F0.toInt()
            }

            val subtitleText = when {
                snapshot.isLegendary || snapshot.currentStreak >= 1000 ->
                    "Efsanevi zirve • Bundan sonrası yok"
                completedToday ->
                    "Bugünkü hedef tamam! En uzun: ${snapshot.longestStreak} gün"
                snapshot.currentStreak > 0 ->
                    "Seriyi korumak için $remainingPages sayfa kaldı"
                else ->
                    "Bugün ${snapshot.dailyPageGoal} sayfa oku, serini başlat"
            }

            views.setTextViewText(R.id.widget_streak_value, streakHeadline)
            views.setTextViewText(R.id.widget_status_pill, statusPill)
            views.setTextColor(R.id.widget_status_pill, pillTextColor)
            views.setTextViewText(R.id.widget_streak_subtitle, subtitleText)
            views.setTextViewText(
                R.id.widget_today_progress_label,
                "Bugün: $pagesToday / ${snapshot.dailyPageGoal} sayfa",
            )
            views.setTextViewText(R.id.widget_progress_percent, "$progressPct%")
            views.setProgressBar(R.id.widget_progress_bar, 100, progressPct, false)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                7701,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            return views
        }

        fun updateAllWidgets(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val component = ComponentName(context, NytheronStreakWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isNotEmpty()) {
                    val snapshot = ReadingReminderScheduler.loadLiveStreakSnapshot(context)
                    val views = buildRemoteViews(context, snapshot)
                    ids.forEach { id -> manager.updateAppWidget(id, views) }
                }
            }
        }

        /**
         * Requests the launcher to pin the minimalist streak widget directly to the home screen
         * (Android 8.0 / API 26+). Returns true if the system pinning dialog was invoked.
         */
        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            return runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return false
                if (!manager.isRequestPinAppWidgetSupported) return false
                val provider = ComponentName(context, NytheronStreakWidgetProvider::class.java)
                manager.requestPinAppWidget(provider, null, null)
            }.getOrDefault(false)
        }
    }
}
