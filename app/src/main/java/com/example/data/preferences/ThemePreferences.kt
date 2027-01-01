package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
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

class ThemePreferences(private val context: Context) {
    private val themeModeKey = stringPreferencesKey("app_theme_mode")

    val themeMode: Flow<AppThemeMode> = context.applicationContext.nytheronSettingsDataStore.data
        .catch { exception ->
            if (exception is CancellationException) {
                throw exception
            }
            emit(androidx.datastore.preferences.core.emptyPreferences())
        }
        .map { prefs ->
            AppThemeMode.fromKey(prefs[themeModeKey])
        }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.applicationContext.nytheronSettingsDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.key
        }
    }
}
