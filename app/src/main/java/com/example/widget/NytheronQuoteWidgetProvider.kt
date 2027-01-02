package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.model.BookQuote
import com.example.data.model.ClassicQuotesPool
import com.example.data.model.ClubSharedQuote
import com.example.data.preferences.QuoteWidgetSourceMode
import com.example.data.preferences.QuoteWidgetVisualStyle
import org.json.JSONArray
import org.json.JSONObject

data class DailyQuoteSnapshot(
    val text: String,
    val bookTitle: String,
    val bookAuthor: String,
    val totalSavedQuotes: Int,
    val sourceBadge: String = "Klasik",
    val visualStyle: QuoteWidgetVisualStyle = QuoteWidgetVisualStyle.MIDNIGHT_COBALT,
)

/**
 * Endless personalized home screen quote widget:
 * Combines 156 curated Turkish & world classics (shuffled deterministically per user so
 * everyone receives a different quote on the same day!), live growing community quotes,
 * and the user's own saved/favorite quotes. Tap "Sonraki ↻" on the widget to cycle quotes!
 */
class NytheronQuoteWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val snapshot = loadDailyQuoteSnapshot(context)
        appWidgetIds.forEach { widgetId ->
            appWidgetManager.updateAppWidget(widgetId, buildRemoteViews(context, snapshot))
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT_QUOTE) {
            incrementQuoteOffset(context)
            updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_NEXT_QUOTE = "com.example.widget.ACTION_NEXT_QUOTE"
        private const val PREFS_NAME = "nytheron_quote_widget_prefs"
        private const val KEY_QUOTES_JSON = "saved_quotes_json"
        private const val KEY_CLUB_QUOTES_JSON = "club_quotes_json"
        private const val KEY_USER_SEED = "user_seed"
        private const val KEY_SOURCE_MODE = "source_mode"
        private const val KEY_VISUAL_STYLE = "visual_style"
        private const val KEY_MANUAL_OFFSET = "manual_offset"

        fun saveQuotesSnapshot(
            context: Context,
            quotes: List<BookQuote>,
            clubQuotes: List<ClubSharedQuote> = emptyList(),
            userSeed: String = "nytheron_reader",
            sourceMode: QuoteWidgetSourceMode = QuoteWidgetSourceMode.MIXED,
            visualStyle: QuoteWidgetVisualStyle = QuoteWidgetVisualStyle.MIDNIGHT_COBALT,
        ) {
            runCatching {
                val personalArr = JSONArray()
                quotes.take(80).forEach { q ->
                    if (q.text.isNotBlank()) {
                        personalArr.put(
                            JSONObject().apply {
                                put("text", q.text.trim().take(280))
                                put("bookTitle", q.bookTitle.trim().take(120))
                                put("bookAuthor", q.bookAuthor.trim().take(120))
                                put("isFavorite", q.isFavorite)
                            }
                        )
                    }
                }
                val clubArr = JSONArray()
                clubQuotes.take(80).forEach { cq ->
                    if (cq.text.isNotBlank()) {
                        clubArr.put(
                            JSONObject().apply {
                                put("text", cq.text.trim().take(280))
                                put("bookTitle", cq.bookTitle.trim().take(120))
                                put("bookAuthor", cq.bookAuthor.trim().take(120))
                            }
                        )
                    }
                }
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_QUOTES_JSON, personalArr.toString())
                    .putString(KEY_CLUB_QUOTES_JSON, clubArr.toString())
                    .putString(KEY_USER_SEED, userSeed.ifBlank { "nytheron_reader" })
                    .putString(KEY_SOURCE_MODE, sourceMode.key)
                    .putString(KEY_VISUAL_STYLE, visualStyle.key)
                    .apply()
            }
        }

        fun updateWidgetPreferences(
            context: Context,
            sourceMode: QuoteWidgetSourceMode,
            visualStyle: QuoteWidgetVisualStyle,
        ) {
            runCatching {
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_SOURCE_MODE, sourceMode.key)
                    .putString(KEY_VISUAL_STYLE, visualStyle.key)
                    .apply()
            }
            updateAllWidgets(context)
        }

        private fun incrementQuoteOffset(context: Context) {
            runCatching {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val next = (prefs.getInt(KEY_MANUAL_OFFSET, 0) + 1) % 100000
                prefs.edit().putInt(KEY_MANUAL_OFFSET, next).apply()
            }
        }

        fun loadDailyQuoteSnapshot(context: Context): DailyQuoteSnapshot {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val userSeed = prefs.getString(KEY_USER_SEED, "nytheron_reader").orEmpty().ifBlank { "nytheron_reader" }
            val sourceMode = QuoteWidgetSourceMode.fromKey(prefs.getString(KEY_SOURCE_MODE, null))
            val visualStyle = QuoteWidgetVisualStyle.fromKey(prefs.getString(KEY_VISUAL_STYLE, null))
            val manualOffset = prefs.getInt(KEY_MANUAL_OFFSET, 0)
            val epochDay = ClassicQuotesPool.currentEpochDay()

            val personal = parseQuotes(prefs.getString(KEY_QUOTES_JSON, null))
            val club = parseQuotes(prefs.getString(KEY_CLUB_QUOTES_JSON, null))
            val favorites = personal.filter { it.isFavorite }

            val combinedPool: List<Triple<String, String, Pair<String, String>>> = when (sourceMode) {
                QuoteWidgetSourceMode.PINNED -> {
                    val first = favorites.firstOrNull() ?: personal.firstOrNull()
                    if (first != null) {
                        listOf(Triple(first.text, first.bookTitle, first.bookAuthor to "Sabit"))
                    } else {
                        val c = ClassicQuotesPool.quoteForDay(userSeed, 0, epochDay)
                        listOf(Triple(c.text, c.bookTitle, c.bookAuthor to "Klasik"))
                    }
                }
                QuoteWidgetSourceMode.FAVORITES -> {
                    if (favorites.isNotEmpty()) {
                        favorites.map { Triple(it.text, it.bookTitle, it.bookAuthor to "Favori") }
                    } else {
                        buildMixedPool(userSeed, epochDay, manualOffset, personal, club)
                    }
                }
                QuoteWidgetSourceMode.PERSONAL -> {
                    if (personal.isNotEmpty()) {
                        personal.map { Triple(it.text, it.bookTitle, it.bookAuthor to "Defterim") }
                    } else {
                        buildMixedPool(userSeed, epochDay, manualOffset, personal, club)
                    }
                }
                QuoteWidgetSourceMode.CLASSICS -> {
                    val c = ClassicQuotesPool.quoteForDay(userSeed, manualOffset, epochDay)
                    return DailyQuoteSnapshot(
                        text = c.text,
                        bookTitle = c.bookTitle,
                        bookAuthor = c.bookAuthor,
                        totalSavedQuotes = ClassicQuotesPool.allClassics.size,
                        sourceBadge = "Klasik",
                        visualStyle = visualStyle,
                    )
                }
                QuoteWidgetSourceMode.MIXED -> {
                    buildMixedPool(userSeed, epochDay, manualOffset, personal, club)
                }
            }

            if (combinedPool.isEmpty()) {
                val c = ClassicQuotesPool.quoteForDay(userSeed, manualOffset, epochDay)
                return DailyQuoteSnapshot(
                    text = c.text,
                    bookTitle = c.bookTitle,
                    bookAuthor = c.bookAuthor,
                    totalSavedQuotes = ClassicQuotesPool.allClassics.size,
                    sourceBadge = "Klasik",
                    visualStyle = visualStyle,
                )
            }

            val index = if (sourceMode == QuoteWidgetSourceMode.PINNED) {
                0
            } else {
                val seedHash = kotlin.math.abs(userSeed.hashCode())
                (epochDay + manualOffset + seedHash) % combinedPool.size
            }
            val picked = combinedPool[index]
            return DailyQuoteSnapshot(
                text = picked.first,
                bookTitle = picked.second,
                bookAuthor = picked.third.first,
                totalSavedQuotes = combinedPool.size,
                sourceBadge = picked.third.second,
                visualStyle = visualStyle,
            )
        }

        private data class ParsedQuote(
            val text: String,
            val bookTitle: String,
            val bookAuthor: String,
            val isFavorite: Boolean,
        )

        private fun parseQuotes(raw: String?): List<ParsedQuote> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val text = obj.optString("text", "").trim()
                        if (text.isNotBlank()) {
                            add(
                                ParsedQuote(
                                    text = text,
                                    bookTitle = obj.optString("bookTitle", "Alıntı Defterim"),
                                    bookAuthor = obj.optString("bookAuthor", ""),
                                    isFavorite = obj.optBoolean("isFavorite", false),
                                )
                            )
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }

        private fun buildMixedPool(
            userSeed: String,
            epochDay: Int,
            manualOffset: Int,
            personal: List<ParsedQuote>,
            club: List<ParsedQuote>,
        ): List<Triple<String, String, Pair<String, String>>> {
            val cycle = ((epochDay + manualOffset) / ClassicQuotesPool.allClassics.size).coerceAtLeast(0)
            val classics = ClassicQuotesPool.shuffledForUser(userSeed, cycle)
            val result = mutableListOf<Triple<String, String, Pair<String, String>>>()
            // Interleave personal, community, and shuffled 156 classics so every user gets rich variety
            val maxLen = maxOf(classics.size, personal.size, club.size)
            for (i in 0 until maxLen) {
                if (i < personal.size) {
                    val p = personal[i]
                    result += Triple(p.text, p.bookTitle, p.bookAuthor to "Defterim")
                }
                if (i < club.size) {
                    val cq = club[i]
                    result += Triple(cq.text, cq.bookTitle, cq.bookAuthor to "Topluluk")
                }
                if (i < classics.size) {
                    val c = classics[i]
                    result += Triple(c.text, c.bookTitle, c.bookAuthor to "Klasik")
                }
            }
            return result
        }

        fun buildRemoteViews(
            context: Context,
            snapshot: DailyQuoteSnapshot = loadDailyQuoteSnapshot(context),
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_nytheron_quote)
            val displayQuote = "“${snapshot.text.trim().trim('“', '”', '"')}”"
            val sourceLabel = buildString {
                if (snapshot.bookTitle.isNotBlank()) append(snapshot.bookTitle)
                if (snapshot.bookAuthor.isNotBlank()) {
                    if (isNotEmpty()) append(" — ")
                    append(snapshot.bookAuthor)
                }
                if (isEmpty()) append("Nytheron Library")
            }

            // Apply chosen widget visual style (Midnight Cobalt / Antique Parchment / Minimal Ivory)
            when (snapshot.visualStyle) {
                QuoteWidgetVisualStyle.MIDNIGHT_COBALT -> {
                    views.setInt(R.id.widget_quote_root, "setBackgroundResource", R.drawable.bg_widget_streak)
                    views.setTextColor(R.id.widget_quote_header_label, Color.parseColor("#C5D2E8"))
                    views.setTextColor(R.id.widget_quote_text, Color.parseColor("#FAF4E8"))
                    views.setTextColor(R.id.widget_quote_source, Color.parseColor("#E5B869"))
                    views.setTextColor(R.id.widget_quote_count_pill, Color.parseColor("#E5B869"))
                }
                QuoteWidgetVisualStyle.ANTIQUE_PARCHMENT -> {
                    views.setInt(R.id.widget_quote_root, "setBackgroundResource", R.drawable.bg_widget_parchment)
                    views.setTextColor(R.id.widget_quote_header_label, Color.parseColor("#6E5A3E"))
                    views.setTextColor(R.id.widget_quote_text, Color.parseColor("#1D1B18"))
                    views.setTextColor(R.id.widget_quote_source, Color.parseColor("#9C6B1E"))
                    views.setTextColor(R.id.widget_quote_count_pill, Color.parseColor("#1B3168"))
                }
                QuoteWidgetVisualStyle.MINIMAL_IVORY -> {
                    views.setInt(R.id.widget_quote_root, "setBackgroundResource", R.drawable.bg_widget_ivory)
                    views.setTextColor(R.id.widget_quote_header_label, Color.parseColor("#64748B"))
                    views.setTextColor(R.id.widget_quote_text, Color.parseColor("#0F172A"))
                    views.setTextColor(R.id.widget_quote_source, Color.parseColor("#1B3168"))
                    views.setTextColor(R.id.widget_quote_count_pill, Color.parseColor("#1B3168"))
                }
            }

            views.setTextViewText(R.id.widget_quote_header_label, "GÜNÜN ALINTISI • ${snapshot.sourceBadge.uppercase()}")
            views.setTextViewText(R.id.widget_quote_text, displayQuote)
            views.setTextViewText(R.id.widget_quote_source, sourceLabel)
            views.setTextViewText(R.id.widget_quote_count_pill, "Sonraki ↻")

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("nytheron_shortcut_action", "quotes")
            }
            val launchPending = PendingIntent.getActivity(
                context,
                7702,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_quote_root, launchPending)

            val nextIntent = Intent(context, NytheronQuoteWidgetProvider::class.java).apply {
                action = ACTION_NEXT_QUOTE
            }
            val nextPending = PendingIntent.getBroadcast(
                context,
                7709,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_quote_count_pill, nextPending)
            return views
        }

        fun updateAllWidgets(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val component = ComponentName(context, NytheronQuoteWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isNotEmpty()) {
                    val snapshot = loadDailyQuoteSnapshot(context)
                    val views = buildRemoteViews(context, snapshot)
                    ids.forEach { id -> manager.updateAppWidget(id, views) }
                }
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            return runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return false
                if (!manager.isRequestPinAppWidgetSupported) return false
                val provider = ComponentName(context, NytheronQuoteWidgetProvider::class.java)
                manager.requestPinAppWidget(provider, null, null)
            }.getOrDefault(false)
        }
    }
}
