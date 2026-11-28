package com.vigilant.core.system

import com.google.common.truth.Truth.assertThat
import com.vigilant.core.model.StorageEntry
import com.vigilant.core.system.storage.StorageScanner
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CancellationException

class StorageScannerTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun File.file(name: String, bytes: Int, modified: Long? = null) =
        File(this, name).apply { parentFile.mkdirs(); writeBytes(ByteArray(bytes)); modified?.let { setLastModified(it) } }

    /**
     * root/
     *   Movies/big.mp4 (5000, old)   Movies/clip.mp4 (100)   Movies/2023/a.mp4 (1000)
     *   Docs/x.pdf (300)   loose.bin (50)   empty/
     */
    private fun tree(): File {
        val root = tmp.newFolder("root")
        File(root, "Movies").file("big.mp4", 5000, modified = 1_000_000L)
        File(root, "Movies").file("clip.mp4", 100)
        File(root, "Movies/2023").file("a.mp4", 1000)
        File(root, "Docs").file("x.pdf", 300)
        root.file("loose.bin", 50)
        File(root, "empty").mkdirs()
        return root
    }

    private fun scanAll(root: File, batch: Int = 500): Pair<StorageScanner.Result, List<StorageEntry>> {
        val out = mutableListOf<StorageEntry>()
        val result = StorageScanner().scan(root, batchSize = batch) { out += it }
        return result to out
    }

    @Test fun foldersCarryTheTotalOfEverythingInside() {
        val root = tree()
        val (result, entries) = scanAll(root)
        val byName = entries.associateBy { it.path.removePrefix(root.path).ifEmpty { "/" } }

        assertThat(result.totalBytes).isEqualTo(6450)
        assertThat(result.fileCount).isEqualTo(5)
        assertThat(result.directoryCount).isEqualTo(5)
        assertThat(byName.getValue("/").sizeBytes).isEqualTo(6450)
        assertThat(byName.getValue("/Movies").sizeBytes).isEqualTo(6100)
        assertThat(byName.getValue("/Movies").fileCount).isEqualTo(3)
        assertThat(byName.getValue("/Movies/2023").sizeBytes).isEqualTo(1000)
        assertThat(byName.getValue("/empty").sizeBytes).isEqualTo(0)
        assertThat(entries).hasSize(10)
    }

    @Test fun entriesKnowTheirParentAndFilesKeepTheirDate() {
        val root = tree()
        val (_, entries) = scanAll(root)
        val rootEntry = entries.single { it.path == root.path }
        val big = entries.single { it.name == "big.mp4" }

        assertThat(rootEntry.parentPath).isNull()
        assertThat(entries.single { it.name == "Movies" }.parentPath).isEqualTo(root.path)
        assertThat(big.parentPath).isEqualTo(File(root, "Movies").path)
        assertThat(big.isDirectory).isFalse()
        assertThat(big.lastModifiedMs).isEqualTo(1_000_000L)
    }

    @Test fun foldersAreEmittedAfterTheirContent() {
        val root = tree()
        val (_, entries) = scanAll(root)
        val order = entries.map { it.name }
        assertThat(order.indexOf("Movies")).isGreaterThan(order.indexOf("2023"))
        assertThat(order.last()).isEqualTo(root.name)
    }

    @Test fun deliversInBoundedBatchesWithProgress() {
        val root = tree()
        val batches = mutableListOf<Int>()
        var lastProgress: StorageScanner.Progress? = null
        StorageScanner().scan(root, batchSize = 3, onProgress = { lastProgress = it }) { batches += it.size }

        assertThat(batches.sum()).isEqualTo(10)
        assertThat(batches.max()).isAtMost(3)
        assertThat(lastProgress).isEqualTo(StorageScanner.Progress(files = 5, bytes = 6450))
    }

    @Test fun symbolicLinksAreNotFollowedNorCounted() {
        val root = tree()
        Files.createSymbolicLink(File(root, "atalho").toPath(), File(root, "Movies").toPath())
        val (result, entries) = scanAll(root)
        assertThat(result.totalBytes).isEqualTo(6450)
        assertThat(entries.map { it.name }).doesNotContain("atalho")
    }

    @Test fun stopsWhenCancelled() {
        val root = tree()
        var seen = 0
        assertThrows(CancellationException::class.java) {
            StorageScanner().scan(root, batchSize = 1, shouldContinue = { seen < 2 }) { seen += it.size }
        }
        assertThat(seen).isLessThan(10)
    }
}
