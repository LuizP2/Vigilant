package com.vigilant.feature.startup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.vigilant.core.data.repository.RuleRepository
import com.vigilant.core.data.repository.StartupRepository
import com.vigilant.core.domain.DisableHighImpactStartupUseCase
import com.vigilant.core.model.StartupEntry
import com.vigilant.core.model.StartupSummary
import com.vigilant.core.model.StartupTrigger
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StartupViewModel @Inject constructor(
    private val startup: StartupRepository,
    private val rules: RuleRepository,
    private val disableHighImpact: DisableHighImpactStartupUseCase,
) : ViewModel() {
    private val _trigger = MutableStateFlow(StartupTrigger.BOOT)
    val trigger: StateFlow<StartupTrigger> = _trigger.asStateFlow()

    val items: Flow<PagingData<StartupEntry>> = _trigger.flatMapLatest(startup::paged).cachedIn(viewModelScope)

    val summary: StateFlow<StartupSummary> = startup.summary
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StartupSummary(0, 0, 0))

    /** Bumped when a receiver scan lands, so the list reloads (see ProcessesRoute for why). */
    private val _refreshed = MutableStateFlow(0)
    val refreshed: StateFlow<Int> = _refreshed.asStateFlow()

    init {
        // The cached table renders immediately; the receiver scan refreshes it in the background.
        viewModelScope.launch {
            runCatching { startup.refresh() }
            _refreshed.value++
        }
    }

    fun setTrigger(trigger: StartupTrigger) { _trigger.value = trigger }

    fun toggle(entry: StartupEntry, enabled: Boolean) = viewModelScope.launch {
        rules.setStartupBlocked(entry.packageName, entry.label, !enabled)
    }

    fun disableAllHighImpact() = viewModelScope.launch { disableHighImpact() }
}
