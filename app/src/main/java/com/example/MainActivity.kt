package com.example

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.data.model.AppThemeMode
import com.example.data.preferences.ThemePreferences
import com.example.ui.components.NytheronLaunchSplashOverlay
import com.example.ui.navigation.KitaplikApp
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.KitaplikTheme
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val pendingShortcutState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure App Check with launch intent before any UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)
        pendingShortcutState.value = intent?.getStringExtra("nytheron_shortcut_action")
        runCatching { enableEdgeToEdge() }
            .onFailure { err -> Log.w("NytheronStartup", "enableEdgeToEdge failed", err) }
        setContent {
            val themePrefs = remember {
                runCatching { ThemePreferences(applicationContext) }
                    .onFailure { err -> Log.w("NytheronStartup", "ThemePreferences init failed", err) }
                    .getOrNull()
            }
            val themeFlow = remember(themePrefs) { themePrefs?.themeMode ?: emptyFlow() }
            val paletteFlow = remember(themePrefs) { themePrefs?.themePalette ?: emptyFlow() }
            val themeMode by themeFlow.collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)
            val themePalette by paletteFlow.collectAsStateWithLifecycle(initialValue = AppThemePalette.COBALT_PARCHMENT)
            val scope = rememberCoroutineScope()
            var showLaunchSplash by rememberSaveable { mutableStateOf(true) }
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            KitaplikTheme(darkTheme = darkTheme, palette = themePalette) {
                Box(modifier = Modifier.fillMaxSize()) {
                    KitaplikApp(
                        themeMode = themeMode,
                        onThemeModeChange = { next ->
                            scope.launch {
                                runCatching { themePrefs?.setThemeMode(next) }
                                    .onFailure { err -> Log.w("NytheronStartup", "Failed saving theme", err) }
                            }
                        },
                        themePalette = themePalette,
                        onThemePaletteChange = { nextPalette ->
                            scope.launch {
                                runCatching { themePrefs?.setThemePalette(nextPalette) }
                                    .onFailure { err -> Log.w("NytheronStartup", "Failed saving palette", err) }
                            }
                        },
                        pendingShortcutAction = pendingShortcutState.value,
                        onConsumeShortcutAction = { pendingShortcutState.value = null },
                    )

                    if (showLaunchSplash) {
                        NytheronLaunchSplashOverlay(
                            onFinished = { showLaunchSplash = false },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra("nytheron_shortcut_action")?.let { action ->
            pendingShortcutState.value = action
        }
    }
}
