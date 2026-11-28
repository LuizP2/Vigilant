package com.vigilant.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.vigilant.core.model.BackgroundLimit
import com.vigilant.core.model.UsageProfile
import com.vigilant.core.model.UserSettings
import com.vigilant.core.model.OverlayMetric
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsDataSource @Inject constructor(
    @SettingsStore private val store: DataStore<Preferences>,
) {
    val settings: Flow<UserSettings> = store.data.map { it.toSettings() }.distinctUntilChanged()

    suspend fun update(transform: (UserSettings) -> UserSettings) {
        store.edit { prefs ->
            val next = transform(prefs.toSettings())
            prefs[Keys.profile] = next.profile.name
            prefs[Keys.killOnLock] = next.killOnScreenLock
            prefs[Keys.weeklyCleanup] = next.weeklyCleanup
            prefs[Keys.floating] = next.floatingMonitor
            prefs[Keys.daily] = next.dailySummary
            prefs[Keys.bgLimit] = next.backgroundLimit.name
            prefs[Keys.cpuAlert] = next.cpuAlertPercent
            prefs[Keys.theme] = next.theme.name
            prefs[Keys.autoUpdate] = next.autoUpdateCheck
            prefs[Keys.overlayMetrics] = next.overlayMetrics.joinToString(",") { it.name }
            prefs[Keys.overlayPosition] = next.overlayPosition.name
            prefs[Keys.autoModes] = next.autoModes
            prefs[Keys.deepDoze] = next.deepDozeOnLock
        }
    }

    private fun Preferences.toSettings(): UserSettings {
        val d = UserSettings()
        return UserSettings(
            profile = this[Keys.profile].toEnum(d.profile),
            killOnScreenLock = this[Keys.killOnLock] ?: d.killOnScreenLock,
            weeklyCleanup = this[Keys.weeklyCleanup] ?: d.weeklyCleanup,
            floatingMonitor = this[Keys.floating] ?: d.floatingMonitor,
            dailySummary = this[Keys.daily] ?: d.dailySummary,
            backgroundLimit = this[Keys.bgLimit].toEnum(d.backgroundLimit),
            cpuAlertPercent = this[Keys.cpuAlert] ?: d.cpuAlertPercent,
            theme = this[Keys.theme].toEnum(d.theme),
            autoUpdateCheck = this[Keys.autoUpdate] ?: d.autoUpdateCheck,
            overlayMetrics = overlayMetrics(d),
            overlayPosition = this[Keys.overlayPosition].toEnum(d.overlayPosition),
            autoModes = this[Keys.autoModes] ?: d.autoModes,
            deepDozeOnLock = this[Keys.deepDoze] ?: d.deepDozeOnLock,
        )
    }

    /** Stored set, or the default migrated from the 1.3–1.6 single "FPS no monitor" switch. */
    private fun Preferences.overlayMetrics(d: UserSettings): Set<OverlayMetric> {
        this[Keys.overlayMetrics]?.let { raw ->
            val parsed = raw.split(',').mapNotNull { name -> OverlayMetric.entries.firstOrNull { it.name == name } }.toSet()
            if (parsed.isNotEmpty()) return parsed
        }
        return if (this[Keys.legacyOverlayFps] == false) d.overlayMetrics - OverlayMetric.FPS else d.overlayMetrics
    }

    private inline fun <reified E : Enum<E>> String?.toEnum(default: E): E =
        this?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default

    private object Keys {
        val profile = stringPreferencesKey("profile")
        val killOnLock = booleanPreferencesKey("kill_on_lock")
        val weeklyCleanup = booleanPreferencesKey("weekly_cleanup")
        val floating = booleanPreferencesKey("floating_monitor")
        val daily = booleanPreferencesKey("daily_summary")
        val bgLimit = stringPreferencesKey("background_limit")
        val cpuAlert = intPreferencesKey("cpu_alert_percent")
        val theme = stringPreferencesKey("theme")
        val autoUpdate = booleanPreferencesKey("auto_update_check")
        val legacyOverlayFps = booleanPreferencesKey("overlay_fps")
        val overlayMetrics = stringPreferencesKey("overlay_metrics")
        val overlayPosition = stringPreferencesKey("overlay_position")
        val autoModes = booleanPreferencesKey("auto_modes")
        val deepDoze = booleanPreferencesKey("deep_doze_on_lock")
    }
}

