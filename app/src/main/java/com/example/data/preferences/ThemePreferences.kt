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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.nytheronSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nytheron_settings"
)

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
    private val reminderEnabledKey = booleanPreferencesKey("daily_reminder_enabled")
    private val reminderHourKey = intPreferencesKey("daily_reminder_hour")
    private val reminderMinuteKey = intPreferencesKey("daily_reminder_minute")
    private val streakAtRiskEnabledKey = booleanPreferencesKey("streak_at_risk_enabled")
    private val lastCelebratedMilestoneKey = intPreferencesKey("last_celebrated_streak_milestone")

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

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.applicationContext.nytheronSettingsDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.key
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
}
