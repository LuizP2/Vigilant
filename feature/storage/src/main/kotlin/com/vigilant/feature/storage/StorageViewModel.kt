package com.vigilant.feature.storage

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.vigilant.core.common.Clock
import com.vigilant.core.data.repository.StorageRepository
import com.vigilant.core.model.StorageEntry
import com.vigilant.core.model.StorageScanState
import com.vigilant.core.model.StorageScanSummary
import com.vigilant.core.model.StorageUsage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class StorageTab { FOLDERS, LARGEST }

@HiltViewModel
class StorageViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val storage: StorageRepository,
    private val clock: Clock,
) : ViewModel() {
    /** null = the storage root. */
    val path: String? = savedState.toRoute<StorageDestination>().path
    val isRoot: Boolean get() = path == null

    val scanState: StateFlow<StorageScanState> = storage.state
    val summary: StateFlow<StorageScanSummary?> = storage.summary.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val folder: StateFlow<StorageEntry?> = storage.folder(path).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val children: Flow<PagingData<StorageEntry>> = storage.children(path).cachedIn(viewModelScope)
    val largest: Flow<PagingData<StorageEntry>> = storage.largestFiles().cachedIn(viewModelScope)

    private val _tab = MutableStateFlow(StorageTab.FOLDERS)
    val tab: StateFlow<StorageTab> = _tab.asStateFlow()

    private val _hasAccess = MutableStateFlow(storage.hasAccess())
    val hasAccess: StateFlow<Boolean> = _hasAccess.asStateFlow()

    val volume: StorageUsage get() = storage.volume()
    fun now() = clock.nowMs()

    /** First visit with permission and no index yet: scan right away. */
    fun onResume() {
        _hasAccess.value = storage.hasAccess()
        if (isRoot && _hasAccess.value) viewModelScope.launch {
            if (storage.summary.first() == null && scanState.value !is StorageScanState.Scanning) storage.scan()
        }
    }

    fun scan() = storage.scan()
    fun setTab(tab: StorageTab) { _tab.value = tab }
}
