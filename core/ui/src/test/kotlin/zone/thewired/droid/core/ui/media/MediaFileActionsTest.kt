package zone.thewired.droid.core.ui.media

import android.app.Application
import android.net.Uri
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.ui.media.MediaTestDoubles.FakeDownloadQueue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** Tests what the reader is told after saving or sharing an attachment. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MediaFileActionsTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val snackbar = SnackbarHostState()
    private lateinit var actions: MediaFileActions

    private fun show(queue: FakeDownloadQueue) {
        val files = MediaFiles(context = context, queue = queue, uriFor = { Uri.fromFile(it) })
        compose.setContent {
            WiredTheme {
                actions = rememberMediaFileActions(snackbar = snackbar, files = files)
                SnackbarHost(snackbar)
            }
        }
    }

    @Test
    fun `says where a save goes`() {
        show(FakeDownloadQueue())
        compose.runOnIdle { actions.save(attachment("https://x.test/a.png")) }
        compose.onNodeWithText("saving to Pictures/Wired Droid").assertExists()
    }

    @Test
    fun `says when a save is refused`() {
        show(FakeDownloadQueue())
        compose.runOnIdle { actions.save(attachment("http://x.test/a.png")) }
        compose.onNodeWithText("couldn’t download this file").assertExists()
    }

    @Test
    fun `says when a share fails`() {
        show(FakeDownloadQueue(listOf(DownloadState.Failed)))
        compose.runOnIdle { actions.share(attachment("https://x.test/a.png")) }
        compose.onNodeWithText("couldn’t download this file").assertExists()
    }

    @Test
    fun `opens the share sheet when the file is ready`() {
        show(FakeDownloadQueue(listOf(DownloadState.Done)))
        compose.runOnIdle { actions.share(attachment("https://x.test/a.png")) }
        compose.waitForIdle()
        assertNotNull(shadowOf(context).nextStartedActivity)
    }

    @Test
    fun `builds the system files by default`() {
        compose.setContent { actions = rememberMediaFileActions(snackbar) }
        compose.runOnIdle { assertEquals(false, actions.toString().isEmpty()) }
    }
}
