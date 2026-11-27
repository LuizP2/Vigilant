package com.vigilant.core.domain

import com.google.common.truth.Truth.assertThat
import com.vigilant.core.model.BackgroundLimit
import com.vigilant.core.model.DefaultPresets
import com.vigilant.core.model.Preset
import com.vigilant.core.model.UsageProfile
import com.vigilant.core.model.UserSettings
import org.junit.Test

class PresetOverridesTest {
    private val base = UserSettings(profile = UsageProfile.PERFORMANCE, backgroundLimit = BackgroundLimit.DEFAULT, floatingMonitor = false, cpuAlertPercent = 70)

    @Test fun nullOverridesKeepCurrentValues() {
        val out = base.applying(Preset(name = "Só limpar"))
        assertThat(out).isEqualTo(base)
    }

    @Test fun gamePresetOverridesOnlyWhatItDeclares() {
        val game = DefaultPresets.All.first { it.name == "Jogo" }
        val out = base.applying(game)
        assertThat(out.floatingMonitor).isTrue()
        assertThat(out.backgroundLimit).isEqualTo(BackgroundLimit.TWO)
        assertThat(out.profile).isEqualTo(UsageProfile.BALANCED)
        assertThat(out.cpuAlertPercent).isEqualTo(70)
    }
}
