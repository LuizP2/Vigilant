package com.vigilant.feature.processes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.vigilant.core.common.Clock
import com.vigilant.core.data.repository.ConsumptionRepository
import com.vigilant.core.data.repository.MetricsRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.domain.RestrictAppsUseCase
import com.vigilant.core.model.AppConsumption
import com.vigilant.core.model.ConsumptionMetric
import com.vigilant.core.model.ConsumptionWindow
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.model.TemperatureSeries
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConsumptionUiState(
    val metric: ConsumptionMetric = ConsumptionMetric.HEAT,
    val window: ConsumptionWindow = ConsumptionWindow.DAY,
    /** Package name → label of the apps ticked for restriction. */
    val selected: Map<String, String> = emptyMap(),
    val privileged: Boolean = false,
    val message: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ConsumptionViewModel @Inject constructor(
    private val consumption: ConsumptionRepository,
    metrics: MetricsRepository,
    private val restrict: RestrictAppsUseCase,
    private val settings: SettingsRepository,
    private val clock: Clock,
    vigilantUsage: com.vigilant.core.domain.VigilantUsageUseCase,
) : ViewModel() {
    /** Vigilant's own cost: CPU, RAM, Shizuku commands, and the settings that weigh the most. */
    val vigilant: StateFlow<com.vigilant.core.domain.VigilantReport?> = vigilantUsage.report()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _state = MutableStateFlow(ConsumptionUiState())
    val state: StateFlow<ConsumptionUiState> = _state.asStateFlow()

    val ranking: Flow<PagingData<AppConsumption>> = _state
        .map { it.metric to it.window }
        .distinctUntilChanged()
        .flatMapLatest { (metric, window) -> consumption.ranking(metric, window) }
        .cachedIn(viewModelScope)

    val heatTotal: StateFlow<Float> = _state
        .map { it.window }
        .distinctUntilChanged()
        .flatMapLatest { consumption.heatTotal(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0f)

    private val since = clock.nowMs() - DAY_MS

    /** Last 24 h, one peak per half hour. */
    val temperature: StateFlow<TemperatureSeries?> = metrics.history(since)
        .map { TemperatureSeries.of(it, since, clock.nowMs(), buckets = 48) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init { refreshPrivilege() }

    fun refreshPrivilege() = _state.update { it.copy(privileged = settings.permissions().privileged == PrivilegeStatus.GRANTED) }

    fun setMetric(metric: ConsumptionMetric) = _state.update { it.copy(metric = metric) }
    fun setWindow(window: ConsumptionWindow) = _state.update { it.copy(window = window) }

    fun toggle(app: AppConsumption) = _state.update {
        it.copy(selected = if (app.packageName in it.selected) it.selected - app.packageName else it.selected + (app.packageName to app.label))
    }

    fun clearSelection() = _state.update { it.copy(selected = emptyMap()) }

    fun restrictSelected() {
        val chosen = _state.value.selected
        if (chosen.isEmpty()) return
        _state.update { it.copy(selected = emptyMap()) }
        viewModelScope.launch {
            val result = restrict(chosen, restricted = true)
            val apps = if (result.count == 1) chosen.values.first() else "${result.count} apps"
            _state.update {
                it.copy(message = if (result.systemLevel) "$apps bloqueados no segundo plano pelo Android" else "$apps serão encerrados sempre que ficarem em segundo plano")
            }
        }
    }

    fun free(app: AppConsumption) = viewModelScope.launch {
        restrict(mapOf(app.packageName to app.label), restricted = false)
        _state.update { it.copy(message = "${app.label} liberado") }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    private companion object { const val DAY_MS = 24 * 60 * 60_000L }
}
