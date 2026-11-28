package com.vigilant.feature.processes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.vigilant.core.common.Clock
import com.vigilant.core.data.repository.Dashboard
import com.vigilant.core.data.repository.MetricsRepository
import com.vigilant.core.data.repository.ProcessRepository
import com.vigilant.core.data.repository.ProcessSummary
import com.vigilant.core.domain.KillAppUseCase
import com.vigilant.core.model.AppProcess
import com.vigilant.core.model.KillMode
import com.vigilant.core.model.KillResult
import com.vigilant.core.model.ProcessFilter
import com.vigilant.core.model.ProcessSort
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class KillSheet(val process: AppProcess, val mode: KillMode = KillMode.FORCE_STOP)

/** Kill is deferred for [ProcessesViewModel.UNDO_WINDOW_MS] so "Desfazer" is a real undo. */
data class Toast(val message: String, val undoable: Boolean)

data class ProcessesUiState(
    val filter: ProcessFilter = ProcessFilter.ALL,
    val sort: ProcessSort = ProcessSort.RECENT,
    /** Shizuku authorised: per-app CPU/RAM exist, so they can be sorted by. */
    val privileged: Boolean = false,
    val hasUsageAccess: Boolean = true,
    val refreshing: Boolean = false,
    val lastRefreshMs: Long = 0L,
    val sheet: KillSheet? = null,
    val toast: Toast? = null,
)

@HiltViewModel
class ProcessesViewModel @Inject constructor(
    metrics: MetricsRepository,
    private val processes: ProcessRepository,
    private val kill: KillAppUseCase,
    private val clock: Clock,
    private val settings: com.vigilant.core.data.repository.SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ProcessesUiState())
    val state: StateFlow<ProcessesUiState> = _state.asStateFlow()

    val dashboard: StateFlow<Dashboard?> = metrics.dashboard
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val summary: StateFlow<ProcessSummary> = processes.summary
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProcessSummary(0, 0))

    /** Re-paged only when filter/sort change; Room invalidates pages when the snapshot is refreshed. */
    val items: Flow<PagingData<AppProcess>> = _state
        .map { it.filter to it.sort }
        .distinctUntilChanged()
        .flatMapLatest { (filter, sort) -> processes.paged(filter, sort) }
        .cachedIn(viewModelScope)

    private var pendingKill: Job? = null

    fun onResume() = refresh()

    fun refresh() {
        if (_state.value.refreshing) return
        viewModelScope.launch {
            val privileged = settings.permissions().privileged == com.vigilant.core.model.PrivilegeStatus.GRANTED
            _state.update {
                it.copy(
                    refreshing = true,
                    hasUsageAccess = processes.hasUsageAccess(),
                    privileged = privileged,
                    sort = if (!privileged && it.sort in setOf(ProcessSort.CPU, ProcessSort.MEMORY)) ProcessSort.RECENT else it.sort,
                )
            }
            runCatching { processes.refresh() }
            _state.update { it.copy(refreshing = false, lastRefreshMs = clock.nowMs()) }
        }
    }

    fun setFilter(filter: ProcessFilter) = _state.update { it.copy(filter = filter) }

    fun toggleSort() = _state.update {
        val cycle = if (it.privileged) ProcessSort.entries else listOf(ProcessSort.RECENT, ProcessSort.USAGE_TODAY)
        it.copy(sort = cycle[(cycle.indexOf(it.sort) + 1) % cycle.size])
    }

    fun askKill(process: AppProcess) = _state.update { it.copy(sheet = KillSheet(process)) }
    fun pickMode(mode: KillMode) = _state.update { s -> s.copy(sheet = s.sheet?.copy(mode = mode)) }
    fun dismissSheet() = _state.update { it.copy(sheet = null) }

    fun confirmKill() {
        val sheet = _state.value.sheet ?: return
        pendingKill?.cancel()
        _state.update { it.copy(sheet = null, toast = Toast("Encerrando ${sheet.process.label}…", undoable = true)) }
        pendingKill = viewModelScope.launch {
            delay(UNDO_WINDOW_MS)
            val message = when (val r = kill(sheet.process.packageName, sheet.mode)) {
                is KillResult.Killed -> if (sheet.mode == KillMode.FORCE_STOP) "${sheet.process.label} encerrado" else "Serviços de ${sheet.process.label} parados"
                is KillResult.Protected -> "${sheet.process.label} está protegido"
                is KillResult.Unsupported -> r.reason
            }
            _state.update { it.copy(toast = Toast(message, undoable = false)) }
            delay(RESULT_TOAST_MS)
            _state.update { it.copy(toast = null) }
        }
    }

    fun undo() {
        pendingKill?.cancel()
        _state.update { it.copy(toast = null) }
    }

    companion object {
        const val UNDO_WINDOW_MS = 4_000L
        const val RESULT_TOAST_MS = 2_500L
    }
}
