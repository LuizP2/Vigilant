package com.vigilant.app.integration

import androidx.paging.testing.asSnapshot
import com.google.common.truth.Truth.assertThat
import com.vigilant.core.data.repository.StorageRepository
import com.vigilant.core.model.StorageScanState
import com.vigilant.core.testing.FakeStorageAccess
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class StorageIntegrationTest : IntegrationTest() {
    @get:Rule(order = 1) val tmp = TemporaryFolder()

    @Inject lateinit var storage: StorageRepository
    @Inject lateinit var access: FakeStorageAccess

    private val day = 86_400_000L

    private fun File.put(name: String, bytes: Int, ageDays: Long = 0) = File(this, name).apply {
        parentFile.mkdirs(); writeBytes(ByteArray(bytes)); setLastModified(clock.now - ageDays * day)
    }

    /** A phone's shared storage in miniature. */
    private fun phone(): File = tmp.newFolder("sdcard").also { root ->
        File(root, "DCIM/Camera").put("IMG_1.jpg", 3_000)
        File(root, "DCIM/Camera").put("IMG_2.jpg", 2_000)
        File(root, "Download").put("filme-antigo.mkv", 9_000, ageDays = 800)
        File(root, "Download").put("boleto.pdf", 100)
        File(root, "WhatsApp/Media").put("video.mp4", 4_000)
        root.put("solto.zip", 500)
        access.root = root
    }

    @Test fun rootFoldersAreListedHeaviestFirst() = runTest {
        val root = phone()
        val summary = storage.scanNow()!!

        assertThat(summary.totalBytes).isEqualTo(18_600)
        assertThat(summary.fileCount).isEqualTo(6)
        val top = storage.children(null).asSnapshot()
        assertThat(top.map { it.name }).containsExactly("Download", "DCIM", "WhatsApp", "solto.zip").inOrder()
        assertThat(top.first().sizeBytes).isEqualTo(9_100)
        assertThat(storage.folder(null).first()!!.path).isEqualTo(root.path)
    }

    @Test fun drillingDownShowsEachLevelSorted() = runTest {
        val root = phone()
        storage.scanNow()

        val dcim = File(root, "DCIM").path
        assertThat(storage.folder(dcim).first()!!.sizeBytes).isEqualTo(5_000)
        val camera = storage.children(dcim).asSnapshot().single()
        assertThat(camera.name).isEqualTo("Camera")
        assertThat(storage.children(camera.path).asSnapshot().map { it.name }).containsExactly("IMG_1.jpg", "IMG_2.jpg").inOrder()
    }

    @Test fun largestFilesSurfaceTheForgottenOne() = runTest {
        phone()
        storage.scanNow()
        val largest = storage.largestFiles().asSnapshot()
        assertThat(largest.first().name).isEqualTo("filme-antigo.mkv")
        assertThat(largest.none { it.isDirectory }).isTrue()
        assertThat(largest.map { it.sizeBytes }).isInOrder(Comparator.reverseOrder<Long>())
    }

    @Test fun rescanReplacesThePreviousIndex() = runTest {
        val root = phone()
        storage.scanNow()
        File(root, "Download/filme-antigo.mkv").delete()
        clock.advanceMinutes(5)

        val summary = storage.scanNow()!!
        assertThat(summary.totalBytes).isEqualTo(9_600)
        assertThat(storage.largestFiles().asSnapshot().map { it.name }).doesNotContain("filme-antigo.mkv")
        // DCIM (5 000) now outweighs WhatsApp (4 000) and the emptied Download (100).
        assertThat(storage.children(null).asSnapshot().map { it.name }).containsExactly("DCIM", "WhatsApp", "solto.zip", "Download").inOrder()
    }

    @Test fun lastScanIsAvailableImmediately() = runTest {
        phone()
        assertThat(storage.summary.first()).isNull()
        storage.scanNow()
        assertThat(storage.summary.first()!!.scannedAtMs).isEqualTo(clock.now)
        assertThat(storage.state.value).isInstanceOf(StorageScanState.Done::class.java)
    }

    @Test fun withoutPermissionNothingIsScanned() = runTest {
        phone()
        access.granted = false
        assertThat(storage.scanNow()).isNull()
        assertThat(storage.state.value).isEqualTo(StorageScanState.NeedsPermission)
        assertThat(storage.summary.first()).isNull()
    }
}
