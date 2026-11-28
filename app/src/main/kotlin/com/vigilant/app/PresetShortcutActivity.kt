package com.vigilant.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.vigilant.core.domain.ApplyPresetUseCase
import com.vigilant.feature.presets.message
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Invisible target of the launcher shortcuts. NOT exported: only the launcher (which starts
 * shortcuts with Vigilant's own identity) can reach it, never another app.
 */
@AndroidEntryPoint
class PresetShortcutActivity : ComponentActivity() {
    @Inject lateinit var applyPreset: ApplyPresetUseCase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent?.takeIf { it.action == PresetShortcuts.ACTION_APPLY }
            ?.getLongExtra(PresetShortcuts.EXTRA_PRESET_ID, -1L)?.takeIf { it > 0 }
        if (id == null || savedInstanceState != null) return finish()
        lifecycleScope.launch {
            val message = applyPreset(id)?.message() ?: "Modo não encontrado"
            Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
            finish()
        }
    }
}
