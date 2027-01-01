package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.StreakMilestone
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Lightweight, synchronous snapshot persisted in SharedPreferences so both the
 * home screen AppWidget and the Streak-at-Risk BroadcastReceiver can display
 * real-time streak & daily goal progress without blocking on Firestore.
 */
data class StreakWidgetSnapshot(
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val todayPages: Int = 0,
    val dailyPageGoal: Int = 10,
    val todayMinutes: Int = 0,
    val dailyMinuteGoal: Int = 10,
    val todayGoalCompleted: Boolean = false,
    val milestoneBadge: String = "",
    val isLegendary: Boolean = false,
    val lastSyncedDateIso: String = "",
) {
    fun isCompletedForDate(todayIso: String): Boolean =
        todayGoalCompleted && lastSyncedDateIso == todayIso

    fun remainingPagesForDate(todayIso: String): Int {
        val pagesToday = if (lastSyncedDateIso == todayIso) todayPages else 0
        return (dailyPageGoal - pagesToday).coerceAtLeast(0)
    }

    fun progressPercentForDate(todayIso: String): Int {
        if (lastSyncedDateIso != todayIso) return 0
        val pageRatio = todayPages.toFloat() / dailyPageGoal.coerceAtLeast(1).toFloat()
        val minRatio = todayMinutes.toFloat() / dailyMinuteGoal.coerceAtLeast(1).toFloat()
        return (maxOf(pageRatio, minRatio).coerceIn(0f, 1f) * 100f).toInt()
    }
}

object ReadingReminderScheduler {
    const val CHANNEL_ID = "nytheron_daily_reading_reminder"
    const val CHANNEL_AT_RISK_ID = "nytheron_streak_at_risk_alerts"
    const val ACTION_DAILY_REMINDER = "com.example.notifications.ACTION_DAILY_REMINDER"
    const val ACTION_STREAK_AT_RISK = "com.example.notifications.ACTION_STREAK_AT_RISK"

    private const val PREFS_NAME = "nytheron_streak_snapshot"
    private const val NOTIFICATION_ID_DAILY = 4201
    private const val NOTIFICATION_ID_AT_RISK = 4202
    private const val REQUEST_CODE_DAILY = 4201
    private const val REQUEST_CODE_AT_RISK = 4202

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun saveLiveStreakSnapshot(context: Context, snapshot: StreakWidgetSnapshot) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("current_streak", snapshot.currentStreak.coerceAtLeast(0))
            .putInt("longest_streak", snapshot.longestStreak.coerceAtLeast(0))
            .putInt("today_pages", snapshot.todayPages.coerceAtLeast(0))
            .putInt("daily_page_goal", snapshot.dailyPageGoal.coerceAtLeast(1))
            .putInt("today_minutes", snapshot.todayMinutes.coerceAtLeast(0))
            .putInt("daily_minute_goal", snapshot.dailyMinuteGoal.coerceAtLeast(1))
            .putBoolean("today_goal_completed", snapshot.todayGoalCompleted)
            .putString("milestone_badge", snapshot.milestoneBadge)
            .putBoolean("is_legendary", snapshot.isLegendary || snapshot.currentStreak >= 1000)
            .putString("last_synced_date_iso", snapshot.lastSyncedDateIso.ifBlank { todayIso() })
            .apply()
    }

    fun loadLiveStreakSnapshot(context: Context): StreakWidgetSnapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val streak = prefs.getInt("current_streak", 0)
        val defaultBadge = StreakMilestone.highestUnlocked(streak)?.badgeShortTr.orEmpty()
        return StreakWidgetSnapshot(
            currentStreak = streak,
            longestStreak = prefs.getInt("longest_streak", streak),
            todayPages = prefs.getInt("today_pages", 0),
            dailyPageGoal = prefs.getInt("daily_page_goal", 10).coerceAtLeast(1),
            todayMinutes = prefs.getInt("today_minutes", 0),
            dailyMinuteGoal = prefs.getInt("daily_minute_goal", 10).coerceAtLeast(1),
            todayGoalCompleted = prefs.getBoolean("today_goal_completed", false),
            milestoneBadge = prefs.getString("milestone_badge", defaultBadge).orEmpty(),
            isLegendary = prefs.getBoolean("is_legendary", streak >= 1000),
            lastSyncedDateIso = prefs.getString("last_synced_date_iso", "").orEmpty(),
        )
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val dailyChannel = NotificationChannel(
                CHANNEL_ID,
                "Günlük Okuma Hatırlatıcısı",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Günlük okuma hedefinizi ve serinizi korumanız için hatırlatmalar."
            }
            val atRiskChannel = NotificationChannel(
                CHANNEL_AT_RISK_ID,
                "Seri Bozulma Uyarıları",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Gün bitmeden okuma seriniz bozulmak üzereyken gönderilen acil uyarılar."
            }
            manager.createNotificationChannel(dailyChannel)
            manager.createNotificationChannel(atRiskChannel)
        }
    }

    /**
     * Uses AlarmManager.setInexactRepeating (no SCHEDULE_EXACT_ALARM permission required,
     * 100% Google Play compliant and battery friendly).
     */
    fun scheduleDailyReminder(
        context: Context,
        hour: Int,
        minute: Int,
        streakAtRiskEnabled: Boolean = true,
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val dailyCal = nextTriggerCalendar(hour, minute)
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            dailyCal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            buildPendingIntent(context, ACTION_DAILY_REMINDER, REQUEST_CODE_DAILY),
        )

        if (streakAtRiskEnabled) {
            scheduleStreakAtRiskWarning(context)
        } else {
            cancelStreakAtRiskWarning(context)
        }
    }

    /**
     * Schedules a late-evening (22:15) smart check that ONLY notifies the user if they haven't
     * completed today's reading goal yet — preventing streak loss before midnight.
     */
    fun scheduleStreakAtRiskWarning(context: Context) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val warningCal = nextTriggerCalendar(hour = 22, minute = 15)
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            warningCal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            buildPendingIntent(context, ACTION_STREAK_AT_RISK, REQUEST_CODE_AT_RISK),
        )
    }

    fun cancelDailyReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context, ACTION_DAILY_REMINDER, REQUEST_CODE_DAILY))
        cancelStreakAtRiskWarning(context)
    }

    fun cancelStreakAtRiskWarning(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context, ACTION_STREAK_AT_RISK, REQUEST_CODE_AT_RISK))
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun showReminderNotification(
        context: Context,
        title: String? = null,
        body: String? = null,
        isAtRiskWarning: Boolean = false,
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val snapshot = loadLiveStreakSnapshot(context)
        val today = todayIso()
        val remainingPages = snapshot.remainingPagesForDate(today)
        val completedToday = snapshot.isCompletedForDate(today)

        val resolvedTitle = title ?: when {
            isAtRiskWarning && snapshot.currentStreak > 0 ->
                "Serin bozulmak üzere! (${snapshot.currentStreak} gün)"
            isAtRiskWarning ->
                "Bugün henüz okuma girmedin!"
            completedToday ->
                "Harika! ${snapshot.currentStreak} günlük serin bugün güvende"
            snapshot.currentStreak > 0 ->
                "${snapshot.currentStreak} günlük okuma serini koru!"
            else ->
                "Günlük okuma zamanı!"
        }

        val resolvedBody = body ?: when {
            isAtRiskWarning && snapshot.currentStreak > 0 ->
                "Gece yarısına az kaldı! ${snapshot.currentStreak} günlük serini kurtarmak için sadece $remainingPages sayfa gir."
            isAtRiskWarning ->
                "Gün bitmeden en az ${snapshot.dailyPageGoal} sayfa oku ve yeni bir seri başlat."
            completedToday ->
                "Bugünkü hedefini tamamladın. Yeni bir bölüme göz atmak ister misin?"
            snapshot.currentStreak > 0 ->
                "Hedefine $remainingPages sayfa kaldı. Birkaç dakika ayırıp serini +1 gün büyüt!"
            else ->
                "Bugünkü ${snapshot.dailyPageGoal} sayfa hedefin seni bekliyor."
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            if (isAtRiskWarning) REQUEST_CODE_AT_RISK + 10 else REQUEST_CODE_DAILY + 10,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val channelId = if (isAtRiskWarning) CHANNEL_AT_RISK_ID else CHANNEL_ID
        val priority = if (isAtRiskWarning) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT
        val notificationId = if (isAtRiskWarning) NOTIFICATION_ID_AT_RISK else NOTIFICATION_ID_DAILY

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_nytheron_mark)
            .setContentTitle(resolvedTitle)
            .setContentText(resolvedBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(resolvedBody))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        }.getOrDefault(false)
    }

    /**
     * Triggered from ProfileScreen so the user can immediately verify their streak-at-risk alert.
     */
    fun sendTestStreakAlert(context: Context): Boolean {
        val snapshot = loadLiveStreakSnapshot(context)
        val streakText = snapshot.currentStreak.coerceAtLeast(1)
        val remaining = snapshot.remainingPagesForDate(todayIso()).coerceAtLeast(1)
        return showReminderNotification(
            context = context,
            title = "Serin bozulmak üzere! ($streakText gün)",
            body = "Gece yarısından önce sadece $remaining sayfa gir ve Nytheron okuma serini koru!",
            isAtRiskWarning = true,
        )
    }

    private fun nextTriggerCalendar(hour: Int, minute: Int): Calendar =
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

    private fun buildPendingIntent(
        context: Context,
        action: String,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, ReadingReminderReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class ReadingReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: ReadingReminderScheduler.ACTION_DAILY_REMINDER
        val snapshot = ReadingReminderScheduler.loadLiveStreakSnapshot(context)
        val todayIso = ReadingReminderScheduler.todayIso()
        val completedToday = snapshot.isCompletedForDate(todayIso)

        when (action) {
            ReadingReminderScheduler.ACTION_STREAK_AT_RISK -> {
                // Only warn late at night if today's reading goal is NOT completed yet
                if (!completedToday) {
                    ReadingReminderScheduler.showReminderNotification(
                        context = context,
                        isAtRiskWarning = true,
                    )
                }
            }
            else -> {
                ReadingReminderScheduler.showReminderNotification(
                    context = context,
                    isAtRiskWarning = false,
                )
            }
        }
    }
}
