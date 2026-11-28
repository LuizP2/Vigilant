package com.vigilant.core.data.repository

import androidx.paging.Pager
import androidx.paging.PagingData
import androidx.paging.map
import com.vigilant.core.common.ApplicationScope
import com.vigilant.core.common.Clock
import com.vigilant.core.common.IoDispatcher
import com.vigilant.core.data.paging.DefaultPagingConfig
import com.vigilant.core.database.dao.StorageDao
import com.vigilant.core.database.entity.StorageNodeEntity
import com.vigilant.core.database.entity.StorageScanEntity
import com.vigilant.core.model.StorageEntry
import com.vigilant.core.model.StorageScanState
import com.vigilant.core.model.StorageScanSummary
import com.vigilant.core.model.StorageUsage
import com.vigilant.core.system.storage.StorageAccess
import com.vigilant.core.system.storage.StorageScanner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

/**
 * Scans into a fresh scan id while the previous index stays readable, then publishes atomically.
 * Every list is a paged, indexed query against the stored index; nothing re-walks the disk.
 */
@Singleton
internal class DefaultStorageRepository @Inject constructor(
    private val dao: StorageDao,
    private val access: StorageAccess,
    private val clock: Clock,
    @IoDispatcher private val io: CoroutineDispatcher,
    @ApplicationScope private val scope: CoroutineScope,
) : StorageRepository {
    private val scanner = StorageScanner()
    private val _state = MutableStateFlow<StorageScanState>(StorageScanState.Idle)
    override val state: StateFlow<StorageScanState> = _state.asStateFlow()

    private val current: Flow<StorageScanEntity?> = dao.summary().distinctUntilChanged()
    override val summary: Flow<StorageScanSummary?> = current.map { it?.toModel() }

    private var job: Job? = null

    override fun hasAccess() = access.hasAccess()
    override fun volume() = access.volume()

    override fun scan() {
        if (job?.isActive == true) return
        job = scope.launch { scanNow() }
    }

    override suspend fun scanNow(): StorageScanSummary? {
        if (!access.hasAccess()) {
            _state.value = StorageScanState.NeedsPermission
            return null
        }
        val root = access.root()
        val scanId = clock.nowMs()
        val started = System.nanoTime()
        _state.value = StorageScanState.Scanning(0, 0)
        return try {
            val result = withContext(io) {
                val ctx = currentCoroutineContext()
                scanner.scan(
                    root = root,
                    shouldContinue = { ctx.isActive },
                    onProgress = { _state.value = StorageScanState.Scanning(it.files, it.bytes) },
                ) { batch -> dao.insertBlocking(batch.map { StorageNodeEntity.from(scanId, it) }) }
            }
            val entity = StorageScanEntity(
                scanId = scanId, rootPath = root.path, totalBytes = result.totalBytes, fileCount = result.fileCount,
                directoryCount = result.directoryCount, skipped = result.skippedDirectories,
                scannedAtMs = clock.nowMs(), durationMs = (System.nanoTime() - started) / 1_000_000,
            )
            dao.publish(entity)
            entity.toModel().also { _state.value = StorageScanState.Done(it) }
        } catch (c: CancellationException) {
            withContext(NonCancellable) { dao.deleteScan(scanId) }
            _state.value = StorageScanState.Idle
            throw c
        } catch (t: Throwable) {
            dao.deleteScan(scanId)
            _state.value = StorageScanState.Failed(t.message ?: "Falha ao ler o armazenamento")
            null
        }
    }

    override fun children(path: String?): Flow<PagingData<StorageEntry>> = current.flatMapLatest { scan ->
        if (scan == null) flowOf(PagingData.empty())
        else Pager(DefaultPagingConfig) { dao.children(scan.scanId, path ?: scan.rootPath) }.flow.map { page -> page.map { it.toModel() } }
    }

    override fun folder(path: String?): Flow<StorageEntry?> = current.flatMapLatest { scan ->
        if (scan == null) flowOf(null) else dao.node(scan.scanId, path ?: scan.rootPath).map { it?.toModel() }
    }

    override fun largestFiles(minBytes: Long): Flow<PagingData<StorageEntry>> = current.flatMapLatest { scan ->
        if (scan == null) flowOf(PagingData.empty())
        else Pager(DefaultPagingConfig) { dao.largestFiles(scan.scanId, minBytes) }.flow.map { page -> page.map { it.toModel() } }
    }
}
