package com.vigilant.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.vigilant.app.navigation.VigilantApp
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.designsystem.theme.VigilantTheme
import com.vigilant.core.model.AppTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Exported (launcher icon), so it deliberately acts on no intent: shortcuts go to PresetShortcutActivity. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settings: SettingsRepository

    /** null until the saved theme is read; the splash stays up meanwhile so nothing flashes. */
    private var theme by mutableStateOf<AppTheme?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { theme == null }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        lifecycleScope.launch { settings.settings.map { it.theme }.collect { theme = it } }
        setContent {
            val current = theme ?: return@setContent
            LaunchedEffect(current) { applySystemBars(current) }
            VigilantTheme(current) { VigilantApp() }
        }
    }

    private fun applySystemBars(theme: AppTheme) {
        val style = if (theme.isLight) SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT) else SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}
