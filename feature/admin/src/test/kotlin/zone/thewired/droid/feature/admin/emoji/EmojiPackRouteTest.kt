package zone.thewired.droid.feature.admin.emoji

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.core.app.ActivityOptionsCompat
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
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** How long a test lets the view model and the pager do their work before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** Tests the emoji pack screen wired to its view model. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h2000dp")
class EmojiPackRouteTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** How many times the route has left. */
    private var left = 0

    /** A reader that can read whatever is picked. */
    private val reader =
        AdminFileReader {
            MediaUpload(fileName = "new.png", mimeType = "image/png", description = "", bytes = byteArrayOf(1))
        }

    /**
     * Shows the route over a server with the pack "blobs" holding one emoji, and waits for it to arrive. Every launch
     * of the picker answers with [picked], or with a cancel when it is null.
     */
    private fun show(picked: Uri? = null) {
        val packs = session.admin.emojiPacks
        packs.pack = { Outcome.Success(AdminSamples.emojiPack("blobs")) }
        packs.emoji = { _, _ ->
            Outcome.Success(Page(listOf(AdminSamples.packEmoji("blob")), next = null, previous = null))
        }
        packs.addEmoji = { _, _, _ -> Outcome.Success(Unit) }
        packs.delete = { Outcome.Success(Unit) }
        val viewModel =
            EmojiPackViewModel(
                account = key.storageKey,
                packName = "blobs",
                sessions = SessionProvider { session },
                reader = reader,
                log = compose.log,
            )
        val owner = pickerOwner(picked)
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                    EmojiPackRoute(
                        account = key.storageKey,
                        packName = "blobs",
                        handle = "@lain@wired.example",
                        onBack = { left++ },
                        viewModelFactory = viewModelFactory { initializer { viewModel } },
                    )
                }
            }
        }
        compose.waitUntilAtLeastOneExists(hasText(":blob:"), timeoutMillis = WAIT_MILLIS)
    }

    /** An owner whose registry answers every launch of a picker with the image at [uri], or with a cancel. */
    private fun pickerOwner(uri: Uri?): ActivityResultRegistryOwner =
        object : ActivityResultRegistryOwner {
            override val activityResultRegistry: ActivityResultRegistry =
                object : ActivityResultRegistry() {
                    override fun <I : Any?, O : Any?> onLaunch(
                        requestCode: Int,
                        contract: ActivityResultContract<I, O>,
                        input: I,
                        options: ActivityOptionsCompat?,
                    ) {
                        if (uri == null) {
                            dispatchResult(requestCode, Activity.RESULT_CANCELED, null)
                        } else {
                            dispatchResult(requestCode, Activity.RESULT_OK, Intent().apply { data = uri })
                        }
                    }
                }
        }

    /** Types a shortcode and asks for an image. */
    private fun pick() {
        compose.onNodeWithText("shortcode").performTextInput("new")
        compose.onNodeWithText("[pick an image]").performClick()
    }

    @Test
    fun `adds a picked image as an emoji`() {
        show(picked = "content://test/new.png".toUri())
        pick()
        compose.waitUntil(
            timeoutMillis = WAIT_MILLIS,
        ) { "addEmoji blobs new new.png" in session.admin.emojiPacks.calls }
    }

    @Test
    fun `a cancelled pick adds nothing`() {
        show()
        pick()
        compose.waitForIdle()
        assertFalse(
            session.admin.emojiPacks.calls
                .any { it.startsWith("addEmoji") },
        )
    }

    @Test
    fun `deleting the pack leaves the screen`() {
        show()
        compose.onNodeWithText("[delete pack]").performClick()
        compose.onAllNodesWithText("[delete pack]").onLast().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { left > 0 }
        compose.waitForIdle()
        assertEquals(1, left)
    }
}
