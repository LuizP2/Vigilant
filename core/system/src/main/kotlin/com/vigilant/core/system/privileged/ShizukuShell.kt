package com.vigilant.core.system.privileged

import com.vigilant.core.model.PrivilegeStatus
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class ShizukuShell @Inject constructor() : ShellExecutor {
    override fun status(): PrivilegeStatus = TODO()
    override val statusChanges: Flow<PrivilegeStatus> get() = TODO()
    override fun requestPermission() = TODO()
    override suspend fun exec(command: String): ShellResult = TODO()
}

/** Public so tests can swap the shell for a fake with @TestInstallIn. */
@Module
@InstallIn(SingletonComponent::class)
abstract class ShellModule {
    @Binds internal abstract fun shell(impl: ShizukuShell): ShellExecutor
}
