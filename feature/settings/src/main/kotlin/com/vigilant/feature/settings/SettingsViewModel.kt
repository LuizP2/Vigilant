package com.vigilant.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.vigilant.core.data.repository.AppRepository
import com.vigilant.core.data.repository.RuleRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.model.BackgroundLimit
import com.vigilant.core.model.InstalledApp
import com.vigilant.core.model.PermissionsStatus
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.model.UsageProfile
import com.vigilant.core.model.UserSettings
import com.vigilant.core.model.AppTheme
import com.vigilant.core.update.UpdateRepository
import com.vigilant.core.update.UpdateState
import android.content.Intent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class Automation { KILL_ON_LOCK, WEEKLY_CLEANUP, FLOATING_MONITOR, DAILY_SUMMARY }

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repo: SettingsRepository,
    private val rules: RuleRepository,
    apps: AppRepository,
    private val updates: UpdateRepository,
    private val tweaksUseCase: com.vigilant.core.domain.SystemTweaksUseCase,
    private val batterySaverUseCase: com.vigilant.core.domain.BatterySaverUseCase,
    private val adBlockDns: com.vigilant.core.domain.AdBlockDnsUseCase,
) : ViewModel() {

    private val _dns = MutableStateFlow<com.vigilant.core.domain.DnsState?>(null)
    /** Private DNS now and what Reverter would restore. */
    val dns: StateFlow<com.vigilant.core.domain.DnsState?> = _dns.asStateFlow()
    private val _dnsMessage = MutableStateFlow<String?>(null)
    val dnsMessage: StateFlow<String?> = _dnsMessage.asStateFlow()

    fun refreshDns() = viewModelScope.launch { _dns.value = runCatching { adBlockDns.state() }.getOrNull() }

    fun applyDns(hostname: String) = viewModelScope.launch {
        _dnsMessage.value = when (adBlockDns.apply(hostname)) {
            com.vigilant.core.domain.DnsChange.Applied -> "DNS aplicado. Anúncios desses endereços deixam de carregar"
            com.vigilant.core.domain.DnsChange.NeedsManual -> "Sem o Shizuku: copie o endereço e cole em DNS privado"
            com.vigilant.core.domain.DnsChange.Invalid -> "Endereço inválido"
            com.vigilant.core.domain.DnsChange.Failed -> "O Android recusou a mudança. Nada foi alterado"
        }
        _dns.value = adBlockDns.state()
    }

    fun revertDns() = viewModelScope.launch {
        _dnsMessage.value = if (adBlockDns.revert()) "DNS revertido para o que estava antes" else "Não foi possível reverter"
        _dns.value = adBlockDns.state()
    }

    fun showDnsMessage(text: String) { _dnsMessage.value = text }

    /** Live state of the phone's battery saver (quick settings tile, schedules, modes). */
    val batterySaver: StateFlow<Boolean> = batterySaverUseCase.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** [onUnsupported] runs when it can't be flipped from here (no Shizuku). */
    fun setBatterySaver(enabled: Boolean, onUnsupported: () -> Unit) = viewModelScope.launch {
        if (!batterySaverUseCase.set(enabled)) onUnsupported()
    }

    val settings: StateFlow<UserSettings> = repo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    private val _permissions = MutableStateFlow(PermissionsStatus(true, true, true, PrivilegeStatus.UNAVAILABLE))
    val permissions: StateFlow<PermissionsStatus> = _permissions.asStateFlow()

    val exceptions: Flow<PagingData<InstalledApp>> = rules.neverKill().cachedIn(viewModelScope)

    /** Created once; only collected while the picker sheet is open. */
    val pickable: Flow<PagingData<InstalledApp>> = apps.launchable().cachedIn(viewModelScope)

    private val _tweaks = MutableStateFlow<com.vigilant.core.model.SystemTweaksState?>(null)
    val tweaks: StateFlow<com.vigilant.core.model.SystemTweaksState?> = _tweaks.asStateFlow()

    init {
        // Shizuku started/stopped/authorised while this screen is open.
        viewModelScope.launch { repo.privilegeChanges.collect { refreshPermissions() } }
    }

    fun refreshPermissions() {
        refreshDns()
        val now = repo.permissions()
        val becameGranted = now.privileged == PrivilegeStatus.GRANTED && _permissions.value.privileged != PrivilegeStatus.GRANTED
        _permissions.value = now
        if (now.privileged == PrivilegeStatus.GRANTED && (becameGranted || _tweaks.value == null)) loadTweaks()
        if (now.privileged != PrivilegeStatus.GRANTED) _tweaks.value = null
    }

    fun requestShizuku() {
        repo.requestPrivilegedAccess()
        refreshPermissions()
    }

    private fun loadTweaks() = viewModelScope.launch { _tweaks.value = tweaksUseCase.read() }

    fun setDeepDoze(enabled: Boolean) = update { it.copy(deepDozeOnLock = enabled) }
    fun setAnimationScale(scale: Float) = viewModelScope.launch { if (tweaksUseCase.setAnimationScale(scale)) loadTweaks() }
    fun setCachedAppsFreezer(enabled: Boolean) = viewModelScope.launch { if (tweaksUseCase.setCachedAppsFreezer(enabled)) loadTweaks() }

    val updateState: StateFlow<UpdateState> = updates.state
    val currentVersion: String get() = updates.currentVersion

    fun checkUpdate() = updates.check()
    fun downloadUpdate() = updates.download()
    fun installStep(): Intent? = updates.nextInstallStep()
    fun setAutoUpdate(enabled: Boolean) = update { it.copy(autoUpdateCheck = enabled) }
    fun setTheme(theme: AppTheme) = update { it.copy(theme = theme) }
    fun setOverlayMetric(metric: com.vigilant.core.model.OverlayMetric, enabled: Boolean) = update { it.withOverlayMetric(metric, enabled) }
    fun setOverlayPosition(position: com.vigilant.core.model.OverlayPosition) = update { it.copy(overlayPosition = position) }

    fun setProfile(profile: UsageProfile) = update { it.copy(profile = profile) }
    fun setLimit(limit: BackgroundLimit) = update { it.copy(backgroundLimit = limit) }

    fun setAutomation(automation: Automation, enabled: Boolean) = update {
        when (automation) {
            Automation.KILL_ON_LOCK -> it.copy(killOnScreenLock = enabled)
            Automation.WEEKLY_CLEANUP -> it.copy(weeklyCleanup = enabled)
            Automation.FLOATING_MONITOR -> it.copy(floatingMonitor = enabled)
            Automation.DAILY_SUMMARY -> it.copy(dailySummary = enabled)
        }
    }

    fun stepCpuAlert(direction: Int) = update {
        val next = it.cpuAlertPercent + direction * UserSettings.CPU_ALERT_STEP
        it.copy(cpuAlertPercent = next.coerceIn(UserSettings.CPU_ALERT_MIN, UserSettings.CPU_ALERT_MAX))
    }

    fun addException(app: InstalledApp) = viewModelScope.launch { rules.setNeverKill(app.packageName, app.label, true) }
    fun removeException(app: InstalledApp) = viewModelScope.launch { rules.setNeverKill(app.packageName, app.label, false) }

    private fun update(transform: (UserSettings) -> UserSettings) = viewModelScope.launch { repo.update(transform) }
}
