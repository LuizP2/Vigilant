package com.vigilant.feature.presets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.vigilant.core.common.Format
import com.vigilant.core.data.repository.PresetRepository
import com.vigilant.core.data.repository.ProcessRepository
import com.vigilant.core.domain.ApplyPresetUseCase
import com.vigilant.core.domain.DeactivateModeUseCase
import com.vigilant.core.domain.QuickCleanUseCase
import com.vigilant.core.model.ActiveMode
import com.vigilant.core.model.Preset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PresetsUiState(
    val idleMinutes: Int = 10,
    val busy: Boolean = false,
    val message: String? = null,
    /** Bumped on refresh so the eligible count re-queries with a fresh "now". */
    val tick: Int = 0,
)

@HiltViewModel
class PresetsViewModel @Inject constructor(
    private val presets: PresetRepository,
    private val processes: ProcessRepository,
    private val applyPreset: ApplyPresetUseCase,
    private val deactivate: DeactivateModeUseCase,
    private val quickClean: QuickCleanUseCase,
    private val settings: com.vigilant.core.data.repository.SettingsRepository,
) : ViewModel() {
    val autoModes: StateFlow<Boolean> = settings.settings.map { it.autoModes }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun setAutoModes(enabled: Boolean) = viewModelScope.launch { settings.update { it.copy(autoModes = enabled) } }

    private val _state = MutableStateFlow(PresetsUiState())
    val state: StateFlow<PresetsUiState> = _state.asStateFlow()

    val items: Flow<PagingData<Preset>> = presets.paged().cachedIn(viewModelScope)

    val active: StateFlow<ActiveMode?> = presets.active
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val eligible: StateFlow<Int> = _state
        .map { it.idleMinutes to it.tick }
        .distinctUntilChanged()
        .flatMapLatest { (idle, _) -> processes.countIdleBackground(idle) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private var messageJob: Job? = null

    init {
        viewModelScope.launch { presets.ensureDefaults() }
    }

    fun onResume() = viewModelScope.launch {
        runCatching { processes.refresh(withStats = false) }
        _state.update { it.copy(tick = it.tick + 1) }
    }

    fun setIdle(minutes: Int) = _state.update { it.copy(idleMinutes = minutes, tick = it.tick + 1) }

    fun clean() = runBusy {
        val r = quickClean(_state.value.idleMinutes)
        if (r.killed == 0) "Nenhum app para encerrar"
        else Format.plural(r.killed, "app encerrado", "apps encerrados") +
            if (r.freedBytes > 0) " · ${Format.bytes(r.freedBytes)} liberados" else ""
    }

    fun apply(preset: Preset) = runBusy { applyPreset(preset.id)?.message() ?: "Modo não encontrado" }

    fun deactivate() = runBusy {
        val name = active.value?.presetName
        if (deactivate.invoke()) "Modo ${name.orEmpty()} desativado · ajustes restaurados" else "Nenhum modo ativo"
    }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    private fun runBusy(block: suspend () -> String) {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val msg = runCatching { block() }.getOrElse { "Falhou: ${it.message}" }
            _state.update { it.copy(busy = false, message = msg, tick = it.tick + 1) }
            messageJob?.cancel()
            messageJob = launch { delay(MESSAGE_MS); dismissMessage() }
        }
    }

    private companion object { const val MESSAGE_MS = 4_000L }
}
