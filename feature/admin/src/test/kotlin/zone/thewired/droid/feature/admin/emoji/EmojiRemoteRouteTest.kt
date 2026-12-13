package zone.thewired.droid.feature.admin.emoji

import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertFalse

/** How long a test lets the view model and the pager do their work before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** Tests the get-packs screen wired to its view model. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h2000dp")
class EmojiRemoteRouteTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** A reader that answers a zip for whatever is picked. */
    private val reader =
        AdminFileReader {
            MediaUpload(fileName = "blobs.zip", mimeType = "application/zip", description = "", bytes = byteArrayOf(1))
        }

    /**
     * Shows the route over a server that lets the pack "blobs" be downloaded. Every launch of the picker answers
     * with [picked], or with a cancel when it is null.
     */
    private fun show(picked: Uri? = null) {
        val packs = session.admin.emojiPacks
        packs.remotePacks = { _, _ ->
            Outcome.Success(Page(listOf(AdminSamples.emojiPack("blobs")), next = null, previous = null))
        }
        packs.download = { _, _, _ -> Outcome.Success(Unit) }
        packs.uploadArchive = { _, _ -> Outcome.Success(Unit) }
        val viewModel =
            EmojiRemoteViewModel(
                account = key.storageKey,
                sessions = SessionProvider { session },
                reader = reader,
                log = compose.log,
            )
        val owner = pickerOwner(picked)
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                    EmojiRemoteRoute(
                        account = key.storageKey,
                        handle = "@lain@wired.example",
                        onBack = {},
                        viewModelFactory = viewModelFactory { initializer { viewModel } },
                    )
                }
            }
        }
    }

    /** Names a zipped pack and asks for its zip. */
    private fun pickZip() {
        compose.onNodeWithText("pack name").performTextInput("zipped")
        compose.onNodeWithText("[pick a zip]").performClick()
    }

    @Test
    fun `browses another server and downloads a pack`() {
        show()
        compose.onNodeWithText("server, like emoji.example").performTextInput("other.example")
        compose.onNodeWithText("[browse]").performClick()
        compose.waitUntilAtLeastOneExists(hasText("blobs"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("[download]").performClick()
        compose.onAllNodesWithText("[download]").onLast().performClick()
        compose.waitUntil(
            timeoutMillis = WAIT_MILLIS,
        ) { "download other.example blobs blobs" in session.admin.emojiPacks.calls }
        compose.waitUntilAtLeastOneExists(hasText("blobs is on this server now."), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `uploads a picked zip under the typed name`() {
        show(picked = "content://test/blobs.zip".toUri())
        pickZip()
        compose.waitUntil(
            timeoutMillis = WAIT_MILLIS,
        ) { "uploadArchive zipped blobs.zip" in session.admin.emojiPacks.calls }
    }

    @Test
    fun `a cancelled pick uploads nothing`() {
        show()
        pickZip()
        compose.waitForIdle()
        assertFalse(
            session.admin.emojiPacks.calls
                .any { it.startsWith("uploadArchive") },
        )
    }
}
