package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.TestDoubles
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.navigation.entries.adminEntries
import zone.thewired.droid.signin.BrowserLauncher
import kotlin.test.Test

/** Checks how the app moves into, through and out of the admin panel's emoji screens. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, qualifiers = "w360dp-h2000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdminEmojiEntriesTest {
    /** Hosts the destinations. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The session the emoji screens read: a server with one pack, "blobs", holding one emoji. */
    private val session =
        FakeAccountSession(TestDoubles.account("1").key).apply {
            admin.emojiPacks.packs = {
                Outcome.Success(Page(listOf(AdminSamples.emojiPack("blobs")), null, null))
            }
            admin.emojiPacks.pack = { Outcome.Success(AdminSamples.emojiPack("blobs")) }
            admin.emojiPacks.emoji = { _, _ ->
                Outcome.Success(Page(listOf(AdminSamples.packEmoji("blob")), null, null))
            }
            admin.emojiPacks.remotePacks = { _, _ -> Outcome.Success(Page(emptyList(), null, null)) }
        }

    /** The `storageKey` of the account the screens are opened for. */
    private val key = session.account.storageKey

    /**
     * Shows [start] through the admin panel's entries, with the app's own destinations, for an account that has
     * [capability].
     */
    private fun showEntries(
        start: NavKey,
        capability: Capability = Capability.AdminEmojiPacks,
    ) {
        val factories = AdminTestDoubles.factories(session, compose.log)
        compose.setContent {
            val stack = remember { mutableStateListOf(start) }
            val navigator = remember { Navigator(stack) }
            WiredTheme {
                CompositionLocalProvider(LocalAccountCapabilities provides Capabilities(setOf(capability))) {
                    NavDisplay(
                        backStack = stack,
                        onBack = navigator::back,
                        entryProvider =
                            entryProvider<NavKey> {
                                adminEntries(
                                    navigator = navigator,
                                    handle = "@lain@wired.example",
                                    browserLauncher = BrowserLauncher { _, _ -> },
                                    factories = factories,
                                )
                            },
                    )
                }
            }
        }
    }

    /** Waits for a node that reads [text], which the view models' work brings on screen. */
    private fun awaitText(text: String) {
        compose.waitUntilAtLeastOneExists(hasText(text), timeoutMillis = WAIT_MILLIS)
    }

    /** The app's own emoji packs section leads to the server's packs. */
    @Test
    fun `the emoji packs section opens the packs list`() {
        showEntries(AdminHome(account = key))
        compose.onNodeWithText("[emoji packs]").performClick()
        awaitText("blobs")
    }

    /** A tap on a pack's row opens that pack, and back returns to the list. */
    @Test
    fun `a pack opens from the list and goes back`() {
        showEntries(AdminEmojiPacks(account = key))
        awaitText("blobs")
        compose.onNodeWithText("blobs").performClick()
        awaitText(":blob:")
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText(":blob:").assertDoesNotExist()
        compose.onNodeWithText("[new pack]").assertIsDisplayed()
    }

    /** The list's button opens the get-packs screen, and back returns to the list. */
    @Test
    fun `get packs opens and goes back`() {
        showEntries(AdminEmojiPacks(account = key))
        compose.onNodeWithText("[get packs]").performClick()
        awaitText("type a server and browse its shared packs.")
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText("type a server and browse its shared packs.").assertDoesNotExist()
        compose.onNodeWithText("[new pack]").assertIsDisplayed()
    }

    /** The section shows only to an account that may manage emoji packs. */
    @Test
    fun `the section stays hidden without the capability`() {
        showEntries(AdminHome(account = key), capability = Capability.AdminReports)
        compose.onNodeWithText("[reports]").assertIsDisplayed()
        compose.onNodeWithText("[emoji packs]").assertDoesNotExist()
    }
}

/** How long a test lets the view models and the pager do their work before it gives up. */
private const val WAIT_MILLIS = 10_000L
