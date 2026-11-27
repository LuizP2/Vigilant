package com.vigilant.app

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.vigilant.core.common.ApplicationScope
import com.vigilant.core.data.repository.PresetRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Mirrors the first presets as launcher shortcuts (long-press the app icon). */
@Singleton
class PresetShortcuts @Inject constructor(
    @ApplicationContext private val context: Context,
    private val presets: PresetRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {
    fun start() {
        scope.launch { presets.ensureDefaults() }
        presets.shortcuts(MAX_SHORTCUTS).onEach { list ->
            val shortcuts = list.map { p ->
                ShortcutInfoCompat.Builder(context, "preset-${p.id}")
                    .setShortLabel(p.name)
                    .setLongLabel("Modo ${p.name}")
                    .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                    .setIntent(applyIntent(context, p.id))
                    .build()
            }
            runCatching { ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts) }
        }.launchIn(scope)
    }

    companion object {
        const val ACTION_APPLY = "com.vigilant.action.APPLY_PRESET"
        const val EXTRA_PRESET_ID = "preset_id"
        private const val MAX_SHORTCUTS = 4

        fun applyIntent(context: Context, presetId: Long) = Intent(context, MainActivity::class.java)
            .setAction(ACTION_APPLY)
            .putExtra(EXTRA_PRESET_ID, presetId)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
