package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.model.ThemeMode
import com.example.ui.KairoAppShell
import com.example.ui.theme.KairoTheme
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as KairoApplication).container

        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { MainViewModel(appContainer) }
                },
            )
            val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                mainViewModel.attemptAutoSignIn(this@MainActivity)
                if (prefs.autoCheckUpdates) {
                    mainViewModel.checkUpdates()
                }
            }

            val darkTheme = when (prefs.themeMode) {
                ThemeMode.DARK_GRAPHITE -> true
                ThemeMode.LIGHT_MIST -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            KairoTheme(darkTheme = darkTheme) {
                KairoAppShell(
                    container = appContainer,
                    mainViewModel = mainViewModel,
                )
            }
        }
    }
}
