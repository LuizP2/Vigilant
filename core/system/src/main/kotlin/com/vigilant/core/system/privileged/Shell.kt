package com.vigilant.core.system.privileged

import com.vigilant.core.model.PrivilegeStatus
import kotlinx.coroutines.flow.Flow

data class ShellResult(val exitCode: Int, val output: String) {
    val ok: Boolean get() = exitCode == 0
}

/** Port: runs a command with ADB (shell uid) privileges. Production: Shizuku. Tests: a recording fake. */
interface ShellExecutor {
    fun status(): PrivilegeStatus
    val statusChanges: Flow<PrivilegeStatus>
    fun requestPermission()
    suspend fun exec(command: String): ShellResult
}
