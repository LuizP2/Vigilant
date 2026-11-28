package com.vigilant.core.system.privileged

import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Shizuku "user service": Shizuku starts this class in its own process, running as the shell
 * user (ADB privileges). It only ever runs commands built by [ShellCommands].
 */
class ShellService : IShellService.Stub() {
    override fun destroy() = exitProcess(0)

    override fun exec(command: String): String {
        val process = ProcessBuilder("sh", "-c", command).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        val exit = if (process.waitFor(TIMEOUT_S, TimeUnit.SECONDS)) process.exitValue() else { process.destroy(); 124 }
        return "$exit\n$output"
    }

    private companion object { const val TIMEOUT_S = 30L }
}
