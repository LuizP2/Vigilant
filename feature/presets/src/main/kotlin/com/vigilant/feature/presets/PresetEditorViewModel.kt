package com.vigilant.feature.presets

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.vigilant.core.data.repository.AppRepository
import com.vigilant.core.data.repository.PresetRepository
import com.vigilant.core.model.InstalledApp
import com.vigilant.core.model.Preset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditorState(
    val draft: Preset = Preset(name = ""),
    val loading: Boolean = true,
    val isNew: Boolean = true,
    val nameError: Boolean = false,
    val done: Boolean = false,
)

@HiltViewModel
class PresetEditorViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val presets: PresetRepository,
    apps: AppRepository,
) : ViewModel() {
    private val presetId: Long? = savedState.toRoute<PresetEditorDestination>().presetId.takeIf { it > 0 }

    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    val pickable: Flow<PagingData<InstalledApp>> = apps.launchable().cachedIn(viewModelScope)

    init {
        viewModelScope.launch {
            val loaded = presetId?.let { presets.get(it) }
            _state.update { it.copy(draft = loaded ?: it.draft, loading = false, isNew = loaded == null) }
        }
    }

    fun edit(transform: (Preset) -> Preset) = _state.update { it.copy(draft = transform(it.draft), nameError = false) }

    fun addKeep(app: InstalledApp) = edit { p ->
        if (p.keepApps.any { it.packageName == app.packageName }) p else p.copy(keepApps = p.keepApps + app)
    }

    fun addTrigger(app: InstalledApp) = edit { p ->
        if (p.triggerApps.any { it.packageName == app.packageName }) p else p.copy(triggerApps = p.triggerApps + app)
    }

    fun removeTrigger(app: InstalledApp) = edit { p -> p.copy(triggerApps = p.triggerApps.filterNot { it.packageName == app.packageName }) }

    fun removeKeep(app: InstalledApp) = edit { p -> p.copy(keepApps = p.keepApps.filterNot { it.packageName == app.packageName }) }

    fun save() {
        val draft = _state.value.draft
        if (draft.name.isBlank()) return _state.update { it.copy(nameError = true) }
        viewModelScope.launch {
            presets.save(draft)
            _state.update { it.copy(done = true) }
        }
    }

    fun delete() {
        val id = presetId ?: return
        viewModelScope.launch {
            presets.delete(id)
            _state.update { it.copy(done = true) }
        }
    }
}
