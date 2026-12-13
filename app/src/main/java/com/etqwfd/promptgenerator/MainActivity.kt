package com.etqwfd.promptgenerator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import com.etqwfd.promptgenerator.data.AppAppearance
import com.etqwfd.promptgenerator.ui.PromptGeneratorApp
import com.etqwfd.promptgenerator.ui.theme.PromptGeneratorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val container = (application as PromptApp).container
            val settings by container.settings.settings.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val dark = when (settings.appearance) {
                AppAppearance.SYSTEM -> systemDark
                AppAppearance.LIGHT -> false
                AppAppearance.DARK -> true
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            PromptGeneratorTheme(settings.appearance) {
                PromptGeneratorApp(container)
            }
        }
    }
}
