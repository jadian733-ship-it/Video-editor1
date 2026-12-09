package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.core.model.ThemeMode
import com.example.ui.KairoAppShell
import com.example.ui.theme.KairoTheme
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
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

            // CapCut Dual Mode (ThemeMode.SYSTEM / LIGHT_MIST): Crisp light Home hub, obsidian dark Editor.
            val hubDarkTheme = prefs.themeMode == ThemeMode.DARK_GRAPHITE

            KairoTheme(darkTheme = hubDarkTheme) {
                KairoAppShell(
                    container = appContainer,
                    mainViewModel = mainViewModel,
                )
            }
        }
    }
}
