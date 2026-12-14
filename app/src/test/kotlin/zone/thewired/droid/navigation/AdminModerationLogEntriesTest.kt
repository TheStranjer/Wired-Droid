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

/** Checks how the app moves into, out of and past the admin panel's moderation log screen. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, qualifiers = "w360dp-h2000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdminModerationLogEntriesTest {
    /** Hosts the destinations. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The session the moderation log screen reads: a server that has logged one thing. */
    private val session =
        FakeAccountSession(TestDoubles.account("1").key).apply {
            admin.moderationLog.entries = { _, _ ->
                Outcome.Success(Page(listOf(AdminSamples.logEntry("1")), null, null))
            }
        }

    /** The `storageKey` of the account the screens are opened for. */
    private val key = session.account.storageKey

    /**
     * Shows the admin home through the admin panel's entries, with the app's own destinations, for an account that
     * has [capability].
     */
    private fun showAdminHome(capability: Capability = Capability.AdminModerationLog) {
        val factories = AdminTestDoubles.factories(session, compose.log)
        compose.setContent {
            val stack = remember { mutableStateListOf<NavKey>(AdminHome(account = key)) }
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

    /** Waits for a node that reads [text], which the view model's work brings on screen. */
    private fun awaitText(text: String) {
        compose.waitUntilAtLeastOneExists(hasText(text), timeoutMillis = WAIT_MILLIS)
    }

    /** The app's own moderation log section leads to the server's log. */
    @Test
    fun `the moderation log section opens the moderation log screen`() {
        showAdminHome()
        compose.onNodeWithText("[moderation log]").performClick()
        awaitText(LOG_MESSAGE)
    }

    /** Back from the moderation log screen returns to the admin home. */
    @Test
    fun `the moderation log screen goes back to the admin home`() {
        showAdminHome()
        compose.onNodeWithText("[moderation log]").performClick()
        awaitText(LOG_MESSAGE)
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText(LOG_MESSAGE).assertDoesNotExist()
        compose.onNodeWithText("[moderation log]").assertIsDisplayed()
    }

    /** The section shows only to an account that may view the moderation log. */
    @Test
    fun `the moderation log section stays hidden without the capability`() {
        showAdminHome(capability = Capability.AdminReports)
        compose.onNodeWithText("[reports]").assertIsDisplayed()
        compose.onNodeWithText("[moderation log]").assertDoesNotExist()
    }
}

/** What the one entry of the fake server's log says. */
private const val LOG_MESSAGE = "@admin deactivated users: @spammer"

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
