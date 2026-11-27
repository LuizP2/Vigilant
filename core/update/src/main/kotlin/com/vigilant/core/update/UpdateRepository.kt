package com.vigilant.core.update

import android.content.Intent
import com.vigilant.core.common.ApplicationScope
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** App-wide update state machine; survives screen changes so a download keeps going. */
@Singleton
class UpdateRepository @Inject constructor(
    private val source: ReleaseSource,
    private val installer: ApkInstaller,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()
    val currentVersion: String get() = installer.currentVersion

    private var job: Job? = null

    /** Returns the newer release, or null when up to date / on failure. */
    suspend fun checkNow(): Release? {
        _state.value = UpdateState.Checking
        return runCatching { source.latest() }.fold(
            onSuccess = { release ->
                val current = installer.currentVersion
                if (Versions.isNewer(release.version, current)) {
                    _state.value = UpdateState.Available(current, release)
                    release
                } else {
                    _state.value = UpdateState.UpToDate(current)
                    null
                }
            },
            onFailure = {
                _state.value = UpdateState.Failed(it.message ?: "Sem conexão")
                null
            },
        )
    }

    fun check() {
        if (job?.isActive == true) return
        job = scope.launch { checkNow() }
    }

    fun download() {
        val release = (state.value as? UpdateState.Available)?.release ?: return
        if (job?.isActive == true) return
        job = scope.launch {
            _state.value = UpdateState.Downloading(release, 0f)
            runCatching { installer.download(release) { p -> _state.value = UpdateState.Downloading(release, p) } }
                .onSuccess { _state.value = UpdateState.ReadyToInstall(release) }
                .onFailure { _state.value = UpdateState.Failed(it.message ?: "Falha no download") }
        }
    }

    /** Intent to show next: the "allow unknown apps" screen first if needed, else the installer. */
    fun nextInstallStep(): Intent? {
        val release = (state.value as? UpdateState.ReadyToInstall)?.release ?: return null
        val apk = installer.downloaded(release) ?: return null.also { _state.value = UpdateState.Available(currentVersion, release) }
        return if (installer.canInstall()) installer.installIntent(apk) else installer.unknownSourcesSettings()
    }
}

@Module
@InstallIn(SingletonComponent::class)
/** Public so tests can replace it with @TestInstallIn; bindings stay internal. */
abstract class UpdateModule {
    @Binds internal abstract fun source(impl: GitHubReleaseSource): ReleaseSource
}
