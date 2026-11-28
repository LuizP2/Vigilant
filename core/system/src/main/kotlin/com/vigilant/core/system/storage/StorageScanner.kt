package com.vigilant.core.system.storage

import com.vigilant.core.model.StorageEntry
import java.io.File

class StorageScanner {
    data class Progress(val files: Int, val bytes: Long)
    data class Result(val totalBytes: Long, val fileCount: Int, val directoryCount: Int, val skippedDirectories: Int)

    fun scan(
        root: File,
        batchSize: Int = 500,
        shouldContinue: () -> Boolean = { true },
        onProgress: (Progress) -> Unit = {},
        onEntries: (List<StorageEntry>) -> Unit,
    ): Result = TODO()
}
