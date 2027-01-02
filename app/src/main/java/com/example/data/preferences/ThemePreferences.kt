package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppThemeMode
import com.example.ui.theme.AppThemePalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.nytheronSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nytheron_settings"
)

enum class BookshelfStyle(val key: String, val labelTr: String) {
    OAK_WOOD("oak_wood", "Meşe Ahşap"),
    DARK_WALNUT("dark_walnut", "Koyu Ceviz"),
    MODERN_GLASS("modern_glass", "Modern Cam");

    companion object {
        fun fromKey(raw: String?): BookshelfStyle =
            entries.firstOrNull { it.key == raw } ?: OAK_WOOD
    }
}

enum class QuoteWidgetSourceMode(val key: String, val labelTr: String, val descriptionTr: String) {
    MIXED("mixed", "Karışık (Önerilen)", "Kendi + Topluluk + 155+ Klasik"),
    FAVORITES("favorites", "Sadece Favorilerim", "Yıldızladığın alıntılar"),
    PERSONAL("personal", "Kendi Alıntılarım", "Alıntı defterindeki sözler"),
    CLASSICS("classics", "155+ Klasik Seçki", "Türk & dünya edebiyatı klasikleri"),
    PINNED("pinned", "Sabit Tek Alıntı", "Seçtiğin tek söz sabit kalır");

    companion object {
        fun fromKey(raw: String?): QuoteWidgetSourceMode =
            entries.firstOrNull { it.key == raw } ?: MIXED
    }
}

enum class QuoteWidgetVisualStyle(val key: String, val labelTr: String) {
    MIDNIGHT_COBALT("midnight_cobalt", "Gece Kobaltı"),
    ANTIQUE_PARCHMENT("antique_parchment", "Antik Parşömen"),
    MINIMAL_IVORY("minimal_ivory", "Minimal Beyaz");

    companion object {
        fun fromKey(raw: String?): QuoteWidgetVisualStyle =
            entries.firstOrNull { it.key == raw } ?: MIDNIGHT_COBALT
    }
}

data class ReminderSettings(
    val enabled: Boolean = false,
    val hour: Int = 21,
    val minute: Int = 0,
    val streakAtRiskEnabled: Boolean = true,
) {
    val formattedTime: String
        get() = String.format(java.util.Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}

class ThemePreferences(private val context: Context) {
    private val themeModeKey = stringPreferencesKey("app_theme_mode")
    private val themePaletteKey = stringPreferencesKey("app_theme_palette")
    private val bookshelfStyleKey = stringPreferencesKey("bookshelf_visual_style")
    private val quoteWidgetModeKey = stringPreferencesKey("quote_widget_source_mode")
    private val quoteWidgetStyleKey = stringPreferencesKey("quote_widget_visual_style")
    private val reminderEnabledKey = booleanPreferencesKey("daily_reminder_enabled")
    private val reminderHourKey = intPreferencesKey("daily_reminder_hour")
    private val reminderMinuteKey = intPreferencesKey("daily_reminder_minute")
    private val streakAtRiskEnabledKey = booleanPreferencesKey("streak_at_risk_enabled")
    private val lastCelebratedMilestoneKey = intPreferencesKey("last_celebrated_streak_milestone")
    private val onboardingDismissedKey = booleanPreferencesKey("onboarding_wizard_completed")
    private val bookshelfViewModeKey = booleanPreferencesKey("library_bookshelf_view_mode")

    private val safePrefsFlow: Flow<Preferences> = context.applicationContext.nytheronSettingsDataStore.data
        .catch { exception ->
            if (exception is CancellationException) {
                throw exception
            }
            emit(androidx.datastore.preferences.core.emptyPreferences())
        }

    val themeMode: Flow<AppThemeMode> = safePrefsFlow.map { prefs ->
        AppThemeMode.fromKey(prefs[themeModeKey])
    }

    val themePalette: Flow<AppThemePalette> = safePrefsFlow.map { prefs ->
        AppThemePalette.fromKey(prefs[themePaletteKey])
    }

    val bookshelfStyle: Flow<BookshelfStyle> = safePrefsFlow.map { prefs ->
        BookshelfStyle.fromKey(prefs[bookshelfStyleKey])
    }

    val quoteWidgetSourceMode: Flow<QuoteWidgetSourceMode> = safePrefsFlow.map { prefs ->
        QuoteWidgetSourceMode.fromKey(prefs[quoteWidgetModeKey])
    }

    val quoteWidgetVisualStyle: Flow<QuoteWidgetVisualStyle> = safePrefsFlow.map { prefs ->
        QuoteWidgetVisualStyle.fromKey(prefs[quoteWidgetStyleKey])
    }

    val reminderSettings: Flow<ReminderSettings> = safePrefsFlow.map { prefs ->
        ReminderSettings(
            enabled = prefs[reminderEnabledKey] ?: false,
            hour = (prefs[reminderHourKey] ?: 21).coerceIn(0, 23),
            minute = (prefs[reminderMinuteKey] ?: 0).coerceIn(0, 59),
            streakAtRiskEnabled = prefs[streakAtRiskEnabledKey] ?: true,
        )
    }

    val lastCelebratedMilestone: Flow<Int> = safePrefsFlow.map { prefs ->
        prefs[lastCelebratedMilestoneKey] ?: 0
    }

    val onboardingCompletedLocal: Flow<Boolean> = safePrefsFlow.map { prefs ->
        prefs[onboardingDismissedKey] ?: false
    }

    val bookshelfViewMode: Flow<Boolean> = safePrefsFlow.map { prefs ->
        prefs[bookshelfViewModeKey] ?: false
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.applicationContext.nytheronSettingsDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.key
        }
    }

    suspend fun setThemePalette(palette: AppThemePalette) {
        context.applicationContext.nytheronSettingsDataStore.edit { prefs ->
            prefs[themePaletteKey] = palette.key
        }
    }

    suspend fun setBookshelfStyle(style: BookshelfStyle) {
        context.applicationContext.nytheronSettingsDataStore.edit { prefs ->
            prefs[bookshelfStyleKey] = style.key
        }
    }

    suspend fun setQuoteWidgetSourceMode(mode: QuoteWidgetSourceMode) {
        context.applicationContext.nytheronSettingsDataStore.edit { prefs ->
            prefs[quoteWidgetModeKey] = mode.key
        }
    }

    suspend fun setQuoteWidgetVisualStyle(style: QuoteWidgetVisualStyle) {
        context.applicationContext.nytheronSettingsDataStore.edit { prefs ->
            prefs[quoteWidgetStyleKey] = style.key
        }
    }

    suspend fun setReminderSettings(
        enabled: Boolean,
        hour: Int,
        minute: Int,
        streakAtRiskEnabled: Boolean = true,
    ) {
        context.applicationContext.nytheronSettingsDataStore.edit { prefs ->
            prefs[reminderEnabledKey] = enabled
            prefs[reminderHourKey] = hour.coerceIn(0, 23)
            prefs[reminderMinuteKey] = minute.coerceIn(0, 59)
            prefs[streakAtRiskEnabledKey] = streakAtRiskEnabled
        }
    }

    suspend fun setLastCelebratedMilestone(days: Int) {
        context.applicationContext.nytheronSettingsDataStore.edit { prefs ->
            prefs[lastCelebratedMilestoneKey] = days.coerceAtLeast(0)
        }
    }

    suspend fun setOnboardingCompletedLocal(completed: Boolean) {
        context.applicationContext.nytheronSettingsDataStore.edit { prefs ->
            prefs[onboardingDismissedKey] = completed
        }
    }

    suspend fun setBookshelfViewMode(enabled: Boolean) {
        context.applicationContext.nytheronSettingsDataStore.edit { prefs ->
            prefs[bookshelfViewModeKey] = enabled
        }
    }
}
