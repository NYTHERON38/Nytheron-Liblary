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

data class CurrentBookWidgetSnapshot(
    val title: String,
    val author: String,
    val currentPage: Int,
    val totalPages: Int,
) {
    val progressPercent: Int
        get() = if (totalPages <= 0) 0 else ((currentPage * 100) / totalPages).coerceIn(0, 100)
}

class NytheronCurrentBookWidgetProvider : AppWidgetProvider() {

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
        private const val PREFS = "nytheron_current_book_widget"
        private const val KEY_TITLE = "title"
        private const val KEY_AUTHOR = "author"
        private const val KEY_CURRENT = "current_page"
        private const val KEY_TOTAL = "total_pages"

        fun saveSnapshot(
            context: Context,
            title: String,
            author: String,
            currentPage: Int,
            totalPages: Int,
        ) {
            runCatching {
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_TITLE, title.take(120))
                    .putString(KEY_AUTHOR, author.take(100))
                    .putInt(KEY_CURRENT, currentPage.coerceAtLeast(0))
                    .putInt(KEY_TOTAL, totalPages.coerceAtLeast(0))
                    .apply()
            }
        }

        fun loadSnapshot(context: Context): CurrentBookWidgetSnapshot {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return CurrentBookWidgetSnapshot(
                title = prefs.getString(KEY_TITLE, "").orEmpty(),
                author = prefs.getString(KEY_AUTHOR, "").orEmpty(),
                currentPage = prefs.getInt(KEY_CURRENT, 0),
                totalPages = prefs.getInt(KEY_TOTAL, 0),
            )
        }

        fun buildRemoteViews(
            context: Context,
            snapshot: CurrentBookWidgetSnapshot = loadSnapshot(context),
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_nytheron_current_book)
            val hasBook = snapshot.title.isNotBlank()
            views.setTextViewText(
                R.id.widget_book_title,
                if (hasBook) snapshot.title else "Aktif kitabını seç",
            )
            views.setTextViewText(
                R.id.widget_book_author,
                if (hasBook) snapshot.author.ifBlank { "Nytheron Library" } else "Kitaplığından bir kitaba başla",
            )
            val pct = snapshot.progressPercent
            views.setTextViewText(R.id.widget_book_percent_pill, "%$pct")
            views.setTextViewText(
                R.id.widget_book_pages,
                if (hasBook && snapshot.totalPages > 0) {
                    "Sayfa ${snapshot.currentPage} / ${snapshot.totalPages}"
                } else if (hasBook) {
                    "Sayfa ${snapshot.currentPage}"
                } else {
                    "Okumaya başlamak için dokun"
                },
            )
            views.setProgressBar(R.id.widget_book_progress, 100, pct, false)

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context,
                7703,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_current_book_root, pi)
            return views
        }

        fun updateAllWidgets(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val comp = ComponentName(context, NytheronCurrentBookWidgetProvider::class.java)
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
                manager.requestPinAppWidget(ComponentName(context, NytheronCurrentBookWidgetProvider::class.java), null, null)
            }.getOrDefault(false)
        }
    }
}
