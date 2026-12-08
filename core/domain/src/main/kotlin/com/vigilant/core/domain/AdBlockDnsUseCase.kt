package com.vigilant.core.domain

import com.vigilant.core.data.repository.DnsBackupRepository
import com.vigilant.core.model.AdBlockDns
import com.vigilant.core.model.PrivateDns
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.system.control.PrivilegedController
import javax.inject.Inject

enum class DnsChange {
    Applied,
    /** No Shizuku: the user sets it in Android's network settings. */
    NeedsManual,
    Invalid,
    Failed,
}

/** [current] null = can't be read (no Shizuku). [backup] = what Reverter restores; null when Vigilant changed nothing. */
data class DnsState(val current: PrivateDns?, val backup: PrivateDns?, val granted: Boolean)

/**
 * Ad-blocking DNS through Android's own Private DNS. The setting found before the first change is
 * kept until reverted, so switching between servers never loses the user's original choice.
 */
class AdBlockDnsUseCase @Inject constructor(
    private val privileged: PrivilegedController,
    private val backups: DnsBackupRepository,
) {
    private fun granted() = privileged.status() == PrivilegeStatus.GRANTED

    suspend fun state(): DnsState {
        val granted = granted()
        return DnsState(current = if (granted) privileged.privateDns() else null, backup = backups.get(), granted = granted)
    }

    suspend fun apply(hostname: String): DnsChange {
        val host = hostname.trim().lowercase()
        if (!AdBlockDns.isValidHostname(host)) return DnsChange.Invalid
        if (!granted()) return DnsChange.NeedsManual
        val before = privileged.privateDns() ?: return DnsChange.Failed
        if (!privileged.setPrivateDns(PrivateDns.hostname(host))) {
            privileged.setPrivateDns(before) // never leave the mode pointing at a half-set host
            return DnsChange.Failed
        }
        if (backups.get() == null) backups.set(before)
        return DnsChange.Applied
    }

    /** Puts back what was there before Vigilant's first change. */
    suspend fun revert(): Boolean {
        val backup = backups.get() ?: return false
        if (!granted() || !privileged.setPrivateDns(backup)) return false
        backups.set(null)
        return true
    }
}
