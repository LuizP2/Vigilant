package com.vigilant.core.system.storage

import com.vigilant.core.model.StorageEntry
import java.io.File
import java.io.IOException
import java.nio.file.FileVisitOption
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes
import java.util.EnumSet
import java.util.concurrent.CancellationException

/**
 * Walks a tree once and reports every file and folder, folders carrying the recursive total.
 * Post-order (a folder comes after its content), streamed in bounded batches so memory stays flat
 * even with hundreds of thousands of files. Symbolic links are neither followed nor counted.
 * Pure JVM: unit-tested against real temp folders.
 */
class StorageScanner {
    data class Progress(val files: Int, val bytes: Long)
    data class Result(val totalBytes: Long, val fileCount: Int, val directoryCount: Int, val skippedDirectories: Int)

    private class Folder(val path: String, val parentPath: String?, val name: String, val modified: Long) {
        var bytes = 0L
        var files = 0
    }

    fun scan(
        root: File,
        batchSize: Int = 500,
        shouldContinue: () -> Boolean = { true },
        onProgress: (Progress) -> Unit = {},
        onEntries: (List<StorageEntry>) -> Unit,
    ): Result {
        val open = ArrayDeque<Folder>()
        val batch = ArrayList<StorageEntry>(batchSize)
        var files = 0
        var bytes = 0L
        var dirs = 0
        var skipped = 0
        var rootTotal = 0L

        fun checkCancelled() {
            if (!shouldContinue()) throw CancellationException("Varredura cancelada")
        }

        fun emit(entry: StorageEntry) {
            batch += entry
            if (batch.size >= batchSize) {
                onEntries(ArrayList(batch))
                batch.clear()
                checkCancelled()
            }
        }

        Files.walkFileTree(root.toPath(), EnumSet.noneOf(FileVisitOption::class.java), Int.MAX_VALUE, object : SimpleFileVisitor<Path>() {
            override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult {
                checkCancelled()
                if (attrs.isSymbolicLink) return FileVisitResult.SKIP_SUBTREE
                open.addLast(Folder(dir.toString(), open.lastOrNull()?.path, dir.fileName?.toString() ?: dir.toString(), attrs.lastModifiedTime().toMillis()))
                return FileVisitResult.CONTINUE
            }

            override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                if (attrs.isSymbolicLink || !attrs.isRegularFile) return FileVisitResult.CONTINUE
                val parent = open.last()
                val size = attrs.size()
                parent.bytes += size
                parent.files++
                files++
                bytes += size
                emit(StorageEntry(file.toString(), parent.path, file.fileName.toString(), false, size, 1, attrs.lastModifiedTime().toMillis()))
                if (files % PROGRESS_EVERY == 0) onProgress(Progress(files, bytes))
                return FileVisitResult.CONTINUE
            }

            /** Unreadable entries (e.g. Android/data on 11+) are skipped, not fatal. */
            override fun visitFileFailed(file: Path, exc: IOException): FileVisitResult {
                skipped++
                return FileVisitResult.CONTINUE
            }

            override fun postVisitDirectory(dir: Path, exc: IOException?): FileVisitResult {
                val folder = open.removeLast()
                if (exc != null) skipped++
                dirs++
                open.lastOrNull()?.let { it.bytes += folder.bytes; it.files += folder.files } ?: run { rootTotal = folder.bytes }
                emit(StorageEntry(folder.path, folder.parentPath, folder.name, true, folder.bytes, folder.files, folder.modified))
                return FileVisitResult.CONTINUE
            }
        })

        if (batch.isNotEmpty()) onEntries(ArrayList(batch))
        onProgress(Progress(files, bytes))
        return Result(rootTotal, files, dirs, skipped)
    }

    private companion object { const val PROGRESS_EVERY = 250 }
}
