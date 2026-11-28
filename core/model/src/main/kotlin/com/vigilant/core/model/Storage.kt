package com.vigilant.core.model

/** A file or folder in the storage index. Folders carry the total of everything inside them. */
data class StorageEntry(
    val path: String,
    /** null for the scanned root. */
    val parentPath: String?,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    /** Files inside (recursive) for folders; 1 for files. */
    val fileCount: Int,
    val lastModifiedMs: Long,
)

data class StorageScanSummary(
    val rootPath: String,
    val totalBytes: Long,
    val fileCount: Int,
    val directoryCount: Int,
    /** Folders the system would not let us read (e.g. Android/data on 11+). */
    val skippedDirectories: Int,
    val scannedAtMs: Long,
    val durationMs: Long,
)

sealed interface StorageScanState {
    data object Idle : StorageScanState
    data object NeedsPermission : StorageScanState
    data class Scanning(val filesSeen: Int, val bytesSeen: Long) : StorageScanState
    data class Done(val summary: StorageScanSummary) : StorageScanState
    data class Failed(val message: String) : StorageScanState
}

object StorageInsights {
    const val GB = 1024L * 1024 * 1024
    const val LARGE_BYTES = GB
    const val OLD_MS = 365L * 86_400_000L

    /** A big file nobody touched in a year: the classic forgotten download. Folders never qualify. */
    fun isLargeAndOld(entry: StorageEntry, nowMs: Long): Boolean =
        !entry.isDirectory && entry.sizeBytes >= LARGE_BYTES && nowMs - entry.lastModifiedMs >= OLD_MS

    fun share(entry: StorageEntry, parentBytes: Long): Float =
        if (parentBytes <= 0) 0f else (entry.sizeBytes.toFloat() / parentBytes).coerceIn(0f, 1f)
}
