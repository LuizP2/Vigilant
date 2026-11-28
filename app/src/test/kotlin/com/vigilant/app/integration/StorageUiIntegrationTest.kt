package com.vigilant.app.integration

import android.os.Looper
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.vigilant.app.HiltTestActivity
import com.vigilant.core.data.repository.StorageRepository
import com.vigilant.core.designsystem.theme.VigilantTheme
import com.vigilant.core.testing.FakeStorageAccess
import com.vigilant.feature.storage.StorageDestination
import com.vigilant.feature.storage.navigateToStorageFolder
import com.vigilant.feature.storage.storageScreen
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w411dp-h2000dp")
class StorageUiIntegrationTest : IntegrationTest() {
    @get:Rule(order = 1) val compose = createAndroidComposeRule<HiltTestActivity>()
    @get:Rule(order = 2) val tmp = TemporaryFolder()

    @Inject lateinit var storage: StorageRepository
    @Inject lateinit var access: FakeStorageAccess

    private fun waitForText(text: String) = compose.waitUntil(15_000) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(250))
        compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }

    @Test fun tappingAFolderShowsWhatIsInsideIt() {
        val root = tmp.newFolder("sdcard")
        File(root, "Download/Filmes").mkdirs()
        File(root, "Download/Filmes/antigo.mkv").writeBytes(ByteArray(9_000))
        File(root, "Download/nota.txt").writeBytes(ByteArray(10))
        File(root, "Music").mkdirs()
        File(root, "Music/song.mp3").writeBytes(ByteArray(500))
        access.root = root
        runBlocking { storage.scanNow() }

        compose.setContent {
            VigilantTheme {
                val nav = rememberNavController()
                NavHost(nav, startDestination = StorageDestination()) {
                    storageScreen(onOpenFolder = nav::navigateToStorageFolder, onBack = nav::popBackStack)
                }
            }
        }

        waitForText("Download")
        compose.onNodeWithText("Download").performClick()
        waitForText("Filmes")
        waitForText("nota.txt")
        compose.onNodeWithText("Filmes").performClick()
        waitForText("antigo.mkv")
    }
}
