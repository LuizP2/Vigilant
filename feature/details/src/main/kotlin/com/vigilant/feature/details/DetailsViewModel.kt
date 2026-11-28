package com.vigilant.feature.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.vigilant.core.common.Clock
import com.vigilant.core.data.repository.AppRepository
import com.vigilant.core.data.repository.MetricsRepository
import com.vigilant.core.data.repository.RuleRepository
import com.vigilant.core.domain.KillAppUseCase
import com.vigilant.core.model.AppDetails
import com.vigilant.core.model.KillMode
import com.vigilant.core.model.KillResult
import com.vigilant.core.model.MetricSample
import com.vigilant.core.model.UsageBucket
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ChartMetric { CPU, RAM, USAGE }

data class DetailsUiState(
    val metric: ChartMetric = ChartMetric.CPU,
    val usage: List<UsageBucket> = emptyList(),
    val message: String? = null,
    val needsSystemSettings: Boolean = false,
)

@HiltViewModel
class DetailsViewModel @Inject constructor(
    savedState: SavedStateHandle,
    apps: AppRepository,
    metrics: MetricsRepository,
    private val rules: RuleRepository,
    private val kill: KillAppUseCase,
    private val restrict: com.vigilant.core.domain.SetBackgroundRestrictionUseCase,
    private val stopService: com.vigilant.core.domain.StopServiceUseCase,
    private val settings: com.vigilant.core.data.repository.SettingsRepository,
    clock: Clock,
) : ViewModel() {
    /** Shizuku authorised: real force-stop, per-service stop and system-level restriction. */
    val privileged = MutableStateFlow(false)
    fun refreshPrivilege() { privileged.value = settings.permissions().privileged == com.vigilant.core.model.PrivilegeStatus.GRANTED }
    val packageName: String = savedState.toRoute<DetailsDestination>().packageName

    val details: StateFlow<AppDetails?> = apps.details(packageName)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Device history, last 15 min, windowed + capped in SQL. */
    val history: StateFlow<List<MetricSample>> = metrics.history(clock.nowMs() - WINDOW_MS)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _state = MutableStateFlow(DetailsUiState())
    val state: StateFlow<DetailsUiState> = _state.asStateFlow()

    init {
        refreshPrivilege()
        viewModelScope.launch {
            val usage = apps.usageHistory(packageName, days = 7)
            _state.update { it.copy(usage = usage) }
        }
    }

    fun setMetric(metric: ChartMetric) = _state.update { it.copy(metric = metric) }

    fun setRestricted(value: Boolean) = updateRule { label ->
        val result = restrict(packageName, label, value)
        if (value) _state.update {
            it.copy(message = if (result.systemLevel) "Bloqueado no sistema: $label não roda em segundo plano" else "$label será encerrado sempre que ficar em segundo plano")
        }
    }

    fun stop(serviceClass: String) = viewModelScope.launch {
        val name = serviceClass.substringAfterLast('.')
        _state.update { it.copy(message = if (stopService(packageName, serviceClass)) "$name parado" else "O sistema recusou parar $name") }
    }
    fun setNeverKill(value: Boolean) = updateRule { label -> rules.setNeverKill(packageName, label, value) }

    fun forceStop() = viewModelScope.launch {
        val label = details.value?.label ?: packageName
        when (val r = kill(packageName, KillMode.FORCE_STOP)) {
            is KillResult.Killed -> _state.update { it.copy(message = "$label encerrado") }
            is KillResult.Protected -> _state.update { it.copy(message = "$label está nas exceções") }
            is KillResult.Unsupported -> _state.update { it.copy(message = r.reason, needsSystemSettings = true) }
        }
    }

    fun consumeMessage() = _state.update { it.copy(message = null, needsSystemSettings = false) }

    private fun updateRule(block: suspend (String) -> Unit) {
        val label = details.value?.label ?: packageName
        viewModelScope.launch { block(label) }
    }

    private companion object { const val WINDOW_MS = 15 * 60_000L }
}
