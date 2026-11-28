package com.vigilant.app.integration

import android.content.ComponentName
import android.content.Intent
import android.os.Looper
import androidx.paging.testing.asSnapshot
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.vigilant.app.MainActivity
import com.vigilant.app.PresetShortcutActivity
import com.vigilant.app.PresetShortcuts
import com.vigilant.core.data.repository.PresetRepository
import com.vigilant.core.testing.FakeFocusController
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import javax.inject.Inject

/**
 * MainActivity must be exported (launcher icon), so it must not act on intents: otherwise any
 * installed app could silently apply a preset (Do Not Disturb, killing apps, changing settings).
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class ShortcutSecurityTest : IntegrationTest() {
    @Inject lateinit var presets: PresetRepository
    @Inject lateinit var focus: FakeFocusController

    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun gameId(): Long = runBlocking {
        presets.ensureDefaults()
        presets.paged().asSnapshot().single { it.name == "Jogo" }.id
    }

    private fun settle() = repeat(20) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(250))
        Thread.sleep(25)
    }

    @Test fun exportedMainActivityIgnoresApplyPresetIntents() {
        installTypicalPhone()
        val id = gameId()
        val forged = Intent(context, MainActivity::class.java)
            .setAction(PresetShortcuts.ACTION_APPLY)
            .putExtra(PresetShortcuts.EXTRA_PRESET_ID, id)

        Robolectric.buildActivity(MainActivity::class.java, forged).setup()
        settle()

        assertThat(focus.doNotDisturb).isFalse()
        assertThat(device.killed).isEmpty()
        assertThat(runBlocking { presets.activeMode() }).isNull()
    }

    @Test fun shortcutsTargetANonExportedActivity() {
        val intent = PresetShortcuts.applyIntent(context, presetId = 1)
        assertThat(intent.component?.className).isEqualTo(PresetShortcutActivity::class.java.name)

        val info = context.packageManager.getActivityInfo(ComponentName(context, PresetShortcutActivity::class.java), 0)
        assertThat(info.exported).isFalse()
    }

    @Test fun shortcutActivityAppliesThePreset() {
        installTypicalPhone()
        val id = gameId()

        Robolectric.buildActivity(PresetShortcutActivity::class.java, PresetShortcuts.applyIntent(context, id)).setup()
        repeat(40) { if (!focus.doNotDisturb) settle() }

        assertThat(focus.doNotDisturb).isTrue()
        assertThat(runBlocking { presets.activeMode() }?.presetId).isEqualTo(id)
    }
}
