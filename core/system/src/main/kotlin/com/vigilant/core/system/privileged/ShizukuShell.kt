package com.vigilant.core.system.privileged

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.vigilant.core.common.IoDispatcher
import com.vigilant.core.model.PrivilegeStatus
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import rikka.shizuku.Shizuku
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Shizuku adapter. Thin on purpose: all logic lives in [ShellPrivilegedController] and is tested
 * over a fake shell; this class only binds [ShellService] and forwards command strings.
 */
@Singleton
internal class ShizukuShell @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) : ShellExecutor {
    private val _status = MutableStateFlow(PrivilegeStatus.UNAVAILABLE)
    override val statusChanges: StateFlow<PrivilegeStatus> = _status.asStateFlow()

    private val bindMutex = Mutex()
    @Volatile private var service: IShellService? = null

    private val serviceArgs = Shizuku.UserServiceArgs(ComponentName(context.packageName, ShellService::class.java.name))
        .daemon(false)
        .processNameSuffix("shell")
        .tag("vigilant-shell")
        .version(SERVICE_VERSION)

    init {
        runCatching {
            Shizuku.addBinderReceivedListenerSticky { status() }
            Shizuku.addBinderDeadListener { service = null; status() }
            Shizuku.addRequestPermissionResultListener { _, _ -> status() }
        }
        status()
    }

    override fun status(): PrivilegeStatus {
        val now = runCatching {
            when {
                !Shizuku.pingBinder() -> if (installed()) PrivilegeStatus.NOT_RUNNING else PrivilegeStatus.UNAVAILABLE
                Shizuku.isPreV11() -> PrivilegeStatus.UNAVAILABLE
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> PrivilegeStatus.GRANTED
                else -> PrivilegeStatus.NOT_GRANTED
            }
        }.getOrDefault(PrivilegeStatus.UNAVAILABLE)
        _status.value = now
        return now
    }

    override fun requestPermission() {
        if (status() == PrivilegeStatus.NOT_GRANTED) runCatching { Shizuku.requestPermission(REQUEST_CODE) }
    }

    override suspend fun exec(command: String): ShellResult = withContext(io) {
        val raw = bound().exec(command)
        ShellResult(exitCode = raw.substringBefore('\n').toIntOrNull() ?: -1, output = raw.substringAfter('\n', ""))
    }

    private suspend fun bound(): IShellService = service ?: bindMutex.withLock {
        service ?: withTimeout(BIND_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                val connection = object : ServiceConnection {
                    override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                        val svc = IShellService.Stub.asInterface(binder)
                        service = svc
                        if (cont.isActive) cont.resume(svc)
                    }
                    override fun onServiceDisconnected(name: ComponentName?) { service = null }
                }
                Shizuku.bindUserService(serviceArgs, connection)
            }
        }
    }

    private fun installed() = runCatching { context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0) }.isSuccess

    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val REQUEST_CODE = 4_221
        private const val SERVICE_VERSION = 1
        private const val BIND_TIMEOUT_MS = 10_000L
    }
}

/** Public so tests can swap the shell for a fake with @TestInstallIn. */
@Module
@InstallIn(SingletonComponent::class)
abstract class ShellModule {
    @Binds internal abstract fun shell(impl: ShizukuShell): ShellExecutor
}
