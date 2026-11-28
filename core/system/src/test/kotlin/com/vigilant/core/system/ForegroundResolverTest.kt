package com.vigilant.core.system

import com.google.common.truth.Truth.assertThat
import com.vigilant.core.system.apps.ActivityEvent
import com.vigilant.core.system.apps.ActivityEvent.Type.PAUSED
import com.vigilant.core.system.apps.ActivityEvent.Type.RESUMED
import com.vigilant.core.system.apps.ActivityEvent.Type.STOPPED
import com.vigilant.core.system.apps.ForegroundResolver
import com.vigilant.core.system.apps.ForegroundState
import org.junit.Test

class ForegroundResolverTest {
    private fun ev(type: ActivityEvent.Type, pkg: String, cls: String = "$pkg.Main") = ActivityEvent(type, pkg, cls)

    @Test fun noActivityEventsMeansUnknown() {
        // A long session in one screen leaves no events in the window: that is "can't tell", not "nothing on screen".
        assertThat(ForegroundResolver.resolve(emptySequence())).isEqualTo(ForegroundState.Unknown)
    }

    @Test fun lastResumedAppIsForeground() {
        val events = sequenceOf(ev(RESUMED, "launcher"), ev(PAUSED, "launcher"), ev(RESUMED, "game"))
        assertThat(ForegroundResolver.resolve(events)).isEqualTo(ForegroundState.Known("game"))
    }

    @Test fun olderActivityOfSameAppPausedAfterNewerResumedKeepsAppForeground() {
        // Splash -> main screen: the system may report the splash pause after the main resume.
        val events = sequenceOf(
            ev(RESUMED, "game", "game.Splash"),
            ev(RESUMED, "game", "game.Main"),
            ev(PAUSED, "game", "game.Splash"),
            ev(STOPPED, "game", "game.Splash"),
        )
        assertThat(ForegroundResolver.resolve(events)).isEqualTo(ForegroundState.Known("game"))
    }

    @Test fun appPausedWithNothingResumedMeansNoForegroundApp() {
        val events = sequenceOf(ev(RESUMED, "game"), ev(PAUSED, "game"))
        assertThat(ForegroundResolver.resolve(events)).isEqualTo(ForegroundState.Known(null))
    }

    @Test fun closingAnOverlayActivityFallsBackToTheAppStillResumed() {
        // Multi-resume (split screen / translucent activity): the other app stays on screen.
        val events = sequenceOf(ev(RESUMED, "game"), ev(RESUMED, "dialog"), ev(PAUSED, "dialog"))
        assertThat(ForegroundResolver.resolve(events)).isEqualTo(ForegroundState.Known("game"))
    }
}
