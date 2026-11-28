package com.vigilant.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.vigilant.core.model.ActiveMode
import com.vigilant.core.model.BackgroundLimit
import com.vigilant.core.model.UsageProfile
import com.vigilant.core.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/** The currently applied preset plus the settings it replaced. */
@Singleton
class ActiveModeDataSource @Inject constructor(
    @SettingsStore private val store: DataStore<Preferences>,
) {
    private val json = Json { ignoreUnknownKeys = true }

    val active: Flow<ActiveMode?> = store.data
        .map { prefs -> prefs[KEY]?.let { runCatching { json.decodeFromString<ActiveModeDto>(it).toModel() }.getOrNull() } }
        .distinctUntilChanged()

    suspend fun current(): ActiveMode? = active.first()

    suspend fun set(mode: ActiveMode?) {
        store.edit { prefs ->
            if (mode == null) prefs.remove(KEY)
            else prefs[KEY] = json.encodeToString(ActiveModeDto.serializer(), ActiveModeDto.from(mode))
        }
    }

    private companion object { val KEY = stringPreferencesKey("active_mode_v1") }
}

@Serializable
private data class ActiveModeDto(
    val presetId: Long,
    val presetName: String,
    val profile: String,
    val killOnLock: Boolean,
    val weeklyCleanup: Boolean,
    val floating: Boolean,
    val daily: Boolean,
    val bgLimit: String,
    val cpuAlert: Int,
    val dnd: Boolean?,
    val automatic: Boolean = false,
    val masterSync: Boolean? = null,
    val animationScale: Float? = null,
    val batterySaver: Boolean? = null,
) {
    fun toModel() = ActiveMode(
        presetId = presetId,
        presetName = presetName,
        previousSettings = UserSettings(
            profile = UsageProfile.entries.firstOrNull { it.name == profile } ?: UsageProfile.BALANCED,
            killOnScreenLock = killOnLock,
            weeklyCleanup = weeklyCleanup,
            floatingMonitor = floating,
            dailySummary = daily,
            backgroundLimit = BackgroundLimit.entries.firstOrNull { it.name == bgLimit } ?: BackgroundLimit.DEFAULT,
            cpuAlertPercent = cpuAlert,
        ),
        previousDoNotDisturb = dnd,
        automatic = automatic,
        previousMasterSync = masterSync,
        previousAnimationScale = animationScale,
        previousBatterySaver = batterySaver,
    )

    companion object {
        fun from(m: ActiveMode) = with(m.previousSettings) {
            ActiveModeDto(
                m.presetId, m.presetName, profile.name, killOnScreenLock, weeklyCleanup,
                floatingMonitor, dailySummary, backgroundLimit.name, cpuAlertPercent, m.previousDoNotDisturb,
                m.automatic, m.previousMasterSync, m.previousAnimationScale, m.previousBatterySaver,
            )
        }
    }
}
