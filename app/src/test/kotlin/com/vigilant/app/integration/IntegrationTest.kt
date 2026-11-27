package com.vigilant.app.integration

import com.vigilant.core.testing.FakeDevice
import com.vigilant.core.testing.FakeDevice.App
import com.vigilant.core.testing.TestClock
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Before
import org.junit.Rule
import org.robolectric.annotation.Config
import javax.inject.Inject

/**
 * Base for integration tests: the real Hilt graph (repositories, use cases, Room, DataStore)
 * with only the Android system ports swapped for fakes from :core:testing.
 * Subclasses need @HiltAndroidTest and @RunWith(RobolectricTestRunner::class).
 */
@Config(application = HiltTestApplication::class, sdk = [34])
abstract class IntegrationTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)

    @Inject lateinit var device: FakeDevice
    @Inject lateinit var clock: TestClock

    @Before fun injectGraph() = hilt.inject()

    /** A typical phone: one app in use, a few in background, a system app and a stale one. */
    protected fun installTypicalPhone() = device.install(
        App("com.android.chrome", "Chrome", lastUsedAgoMin = 0, foregroundTodayMin = 74, inForeground = true),
        App("com.instagram.android", "Instagram", lastUsedAgoMin = 12, foregroundTodayMin = 134, bootReceivers = 4, wakeTriggers = listOf("Rede conectada")),
        App("com.zhiliaoapp.musically", "TikTok", lastUsedAgoMin = 40, foregroundTodayMin = 52, bootReceivers = 3, wakeTriggers = listOf("Rede conectada", "Carregador conectado")),
        App("com.spotify.music", "Spotify", lastUsedAgoMin = 5, foregroundTodayMin = 18, bootReceivers = 1),
        App("com.whatsapp", "WhatsApp", lastUsedAgoMin = 3, foregroundTodayMin = 41, bootReceivers = 2),
        App("com.google.android.gms", "Google Play Services", isSystem = true, lastUsedAgoMin = 1),
        App("com.old.app", "Antigo", lastUsedAgoMin = 8 * 60),
        App("com.vigilant", "Vigilant", lastUsedAgoMin = 0),
    )
}
