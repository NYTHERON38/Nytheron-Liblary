package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppThemeMode
import com.example.data.preferences.ThemePreferences
import com.example.ui.navigation.KitaplikApp
import com.example.ui.theme.KitaplikTheme
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }.onFailure { err ->
            Log.e("NytheronStartup", "Firebase initialization failed", err)
        }
        runCatching { enableEdgeToEdge() }
            .onFailure { err -> Log.w("NytheronStartup", "enableEdgeToEdge failed", err) }
        setContent {
            val themePrefs = remember {
                runCatching { ThemePreferences(applicationContext) }
                    .onFailure { err -> Log.w("NytheronStartup", "ThemePreferences init failed", err) }
                    .getOrNull()
            }
            val themeFlow = remember(themePrefs) {
                themePrefs?.themeMode ?: emptyFlow()
            }
            val themeMode by themeFlow.collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)
            val scope = rememberCoroutineScope()
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            KitaplikTheme(darkTheme = darkTheme) {
                KitaplikApp(
                    themeMode = themeMode,
                    onThemeModeChange = { next ->
                        scope.launch {
                            runCatching { themePrefs?.setThemeMode(next) }
                                .onFailure { err -> Log.w("NytheronStartup", "Failed saving theme", err) }
                        }
                    },
                )
            }
        }
    }
}
