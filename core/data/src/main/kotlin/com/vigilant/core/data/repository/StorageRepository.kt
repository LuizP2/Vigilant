package com.vigilant.core.data.repository

import androidx.paging.PagingData
import com.vigilant.core.model.StorageEntry
import com.vigilant.core.model.StorageScanState
import com.vigilant.core.model.StorageScanSummary
import com.vigilant.core.model.StorageUsage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

interface StorageRepository {
    val state: StateFlow<StorageScanState>
    /** Last finished scan (persisted): shown instantly on cold start. */
    val summary: Flow<StorageScanSummary?>
    fun hasAccess(): Boolean
    fun volume(): StorageUsage
    /** Starts a scan in the app scope (survives navigation). */
    fun scan()
    suspend fun scanNow(): StorageScanSummary?
    /** Children of [path] (null = scanned root), heaviest first. */
    fun children(path: String?): Flow<PagingData<StorageEntry>>
    /** The folder itself (null = root). */
    fun folder(path: String?): Flow<StorageEntry?>
    fun largestFiles(minBytes: Long = 0): Flow<PagingData<StorageEntry>>
}

@Singleton
internal class DefaultStorageRepository @Inject constructor() : StorageRepository {
    override val state: StateFlow<StorageScanState> get() = TODO()
    override val summary: Flow<StorageScanSummary?> get() = TODO()
    override fun hasAccess(): Boolean = TODO()
    override fun volume(): StorageUsage = TODO()
    override fun scan() = TODO()
    override suspend fun scanNow(): StorageScanSummary? = TODO()
    override fun children(path: String?): Flow<PagingData<StorageEntry>> = TODO()
    override fun folder(path: String?): Flow<StorageEntry?> = TODO()
    override fun largestFiles(minBytes: Long): Flow<PagingData<StorageEntry>> = TODO()
}
