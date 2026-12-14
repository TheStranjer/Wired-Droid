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
import androidx.compose.ui.test.performTextInput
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
import zone.thewired.droid.navigation.entries.AdminFactories
import zone.thewired.droid.navigation.entries.adminEntries
import zone.thewired.droid.signin.BrowserLauncher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Checks how the app moves into, through and out of the admin panel's announcement screens. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, qualifiers = "w360dp-h2000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdminAnnouncementEntriesTest {
    /** Hosts the destinations. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The session the announcement screens read: a server with one announcement. */
    private val session =
        FakeAccountSession(TestDoubles.account("1").key).apply {
            admin.announcements.announcements = {
                Outcome.Success(Page(listOf(AdminSamples.announcement("1")), null, null))
            }
            admin.announcements.announcement = { Outcome.Success(AdminSamples.announcement("1")) }
            admin.announcements.create = { Outcome.Success(AdminSamples.announcement("2")) }
        }

    /** The `storageKey` of the account the screens are opened for. */
    private val key = session.account.storageKey

    /** The back stack on show. */
    private val stack = mutableStateListOf<NavKey>()

    /**
     * Shows [start] through the admin panel's entries, with the app's own destinations and the view models of
     * [factories], for an account that may manage announcements.
     */
    private fun showEntries(
        start: NavKey,
        factories: AdminFactories = AdminTestDoubles.factories(session, compose.log),
    ) {
        stack.add(start)
        compose.setContent {
            val navigator = remember { Navigator(stack) }
            val held = Capabilities(setOf(Capability.AdminAnnouncements))
            WiredTheme {
                CompositionLocalProvider(LocalAccountCapabilities provides held) {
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

    /** The app's own announcements section leads to the server's announcements. */
    @Test
    fun `the announcements section opens the list`() {
        showEntries(AdminHome(account = key))
        compose.onNodeWithText("[announcements]").performClick()
        awaitText("Maintenance tonight")
    }

    /** The list's button opens an empty editor, and saving returns to the list. */
    @Test
    fun `new opens the editor and saving goes back`() {
        showEntries(AdminAnnouncements(account = key))
        compose.onNodeWithText("[new announcement]").performClick()
        awaitText("what everyone should know")
        assertEquals(AdminAnnouncementPage(account = key), stack.last())
        compose.onNodeWithText("what everyone should know").performTextInput("Hello")
        compose.onNodeWithText("[save]").performClick()
        awaitText("[new announcement]")
        assertEquals(listOf<NavKey>(AdminAnnouncements(account = key)), stack.toList())
        assertTrue("create Hello" in session.admin.announcements.calls)
    }

    /** A row's button opens the editor for that announcement. */
    @Test
    fun `edit opens the editor on that announcement`() {
        val editor = AdminTestDoubles.announcement(session, compose.log, announcementId = "1")
        showEntries(
            start = AdminAnnouncements(account = key),
            factories = AdminTestDoubles.factories(session, compose.log).copy(announcement = editor),
        )
        awaitText("Maintenance tonight")
        compose.onNodeWithText("[edit]").performClick()
        awaitText("> edit announcement")
        assertEquals(AdminAnnouncementPage(account = key, announcementId = "1"), stack.last())
        assertTrue("announcement 1" in session.admin.announcements.calls)
    }

    /** Back leaves the editor for the list and saves nothing. */
    @Test
    fun `the editor goes back without saving`() {
        showEntries(AdminAnnouncements(account = key))
        compose.onNodeWithText("[new announcement]").performClick()
        awaitText("what everyone should know")
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText("what everyone should know").assertDoesNotExist()
        compose.onNodeWithText("[new announcement]").assertIsDisplayed()
        assertFalse(
            session.admin.announcements.calls
                .any { it.startsWith("create") },
        )
    }
}

/** How long a test lets the view models and the pager do their work before it gives up. */
private const val WAIT_MILLIS = 10_000L
