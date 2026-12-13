package zone.thewired.droid.feature.admin.emoji

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

/** How long a test lets the view model and the pager do their work before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** Tests the emoji packs list wired to its view model. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EmojiPacksRouteTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** The packs that were asked to open. */
    private val opened = mutableListOf<String>()

    /** Shows the route over a server with one pack, and waits for it to arrive. */
    private fun show() {
        session.admin.emojiPacks.packs = {
            Outcome.Success(Page(listOf(AdminSamples.emojiPack("blobs")), next = null, previous = null))
        }
        session.admin.emojiPacks.create = { Outcome.Success(Unit) }
        val viewModel =
            EmojiPacksViewModel(account = key.storageKey, sessions = SessionProvider { session }, log = compose.log)
        compose.setContent {
            WiredTheme {
                EmojiPacksRoute(
                    account = key.storageKey,
                    handle = "@lain@wired.example",
                    onBack = {},
                    onOpenPack = { opened += it },
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("blobs"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `shows the server's packs and opens one`() {
        show()
        compose.onNodeWithText("blobs").performClick()
        assertEquals(listOf("blobs"), opened)
    }

    @Test
    fun `creating a pack asks the server and lists again`() {
        show()
        compose.onNodeWithText("[new pack]").performClick()
        compose.onNodeWithText("pack name").performTextInput("new")
        compose.onNodeWithText("[create]").performClick()
        val calls = session.admin.emojiPacks.calls
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            "create new" in calls && calls.lastIndexOf("packs null") > calls.indexOf("create new")
        }
    }
}
