package com.vigilant.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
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
import com.vigilant.core.domain.ApplyPresetUseCase
import com.vigilant.core.model.AppTheme
import com.vigilant.feature.presets.message
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var applyPreset: ApplyPresetUseCase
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
        if (savedInstanceState == null) handle(intent)
    }

    private fun applySystemBars(theme: AppTheme) {
        val style = if (theme.isLight) SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT) else SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    /** Launcher shortcut → apply the preset right away. */
    private fun handle(intent: Intent?) {
        if (intent?.action != PresetShortcuts.ACTION_APPLY) return
        val id = intent.getLongExtra(PresetShortcuts.EXTRA_PRESET_ID, -1L).takeIf { it > 0 } ?: return
        intent.action = null // don't re-apply on configuration change
        lifecycleScope.launch {
            val message = applyPreset(id)?.message() ?: "Modo não encontrado"
            Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
        }
    }
}
