package com.vigilant.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.vigilant.app.navigation.VigilantApp
import com.vigilant.core.designsystem.theme.VigilantTheme
import com.vigilant.core.domain.ApplyPresetUseCase
import com.vigilant.feature.presets.message
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var applyPreset: ApplyPresetUseCase

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            VigilantTheme { VigilantApp() }
        }
        if (savedInstanceState == null) handle(intent)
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
