package dev.freeteaspoon.textmenucleaner

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.freeteaspoon.textmenucleaner.data.AppContainer
import dev.freeteaspoon.textmenucleaner.data.ThemeMode
import dev.freeteaspoon.textmenucleaner.ui.TextMenuCleanerApp
import dev.freeteaspoon.textmenucleaner.ui.TextMenuCleanerTheme
import dev.freeteaspoon.textmenucleaner.ui.TextMenuCleanerViewModel

class MainActivity : ComponentActivity() {
    private val container by lazy { AppContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialPreferences = container.preferences.loadBlocking()
        setContent {
            val viewModel: TextMenuCleanerViewModel = viewModel(
                factory = TextMenuCleanerViewModel.Factory(container, initialPreferences),
            )
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            val darkBars = when (preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            DisposableEffect(darkBars) {
                val barStyle = SystemBarStyle.auto(
                    Color.TRANSPARENT,
                    Color.TRANSPARENT,
                ) { darkBars }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
                onDispose {}
            }
            TextMenuCleanerTheme(preferences) {
                TextMenuCleanerApp(
                    viewModel = viewModel,
                    preferences = preferences,
                    preferencesRepository = container.preferences,
                )
            }
        }
    }
}
