package com.vigilant.core.data.repository

import com.vigilant.core.datastore.SettingsDataSource
import com.vigilant.core.model.PermissionsStatus
import com.vigilant.core.model.UserSettings
import com.vigilant.core.system.control.PermissionSource
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface SettingsRepository {
    val settings: Flow<UserSettings>
    suspend fun update(transform: (UserSettings) -> UserSettings)
    fun permissions(): PermissionsStatus
    /** Emits whenever the Shizuku state changes (started, stopped, authorised). */
    val privilegeChanges: kotlinx.coroutines.flow.Flow<com.vigilant.core.model.PrivilegeStatus>
    fun requestPrivilegedAccess()
}

@Singleton
internal class DefaultSettingsRepository @Inject constructor(
    private val source: SettingsDataSource,
    private val permissions: PermissionSource,
    private val privileged: com.vigilant.core.system.control.PrivilegedController,
) : SettingsRepository {
    override val privilegeChanges = privileged.statusChanges
    override fun requestPrivilegedAccess() = privileged.requestAccess()
    override val settings: Flow<UserSettings> = source.settings
    override suspend fun update(transform: (UserSettings) -> UserSettings) = source.update(transform)
    override fun permissions(): PermissionsStatus = permissions.status()
}
