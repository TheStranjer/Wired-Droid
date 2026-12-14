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
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.navigation.entries.adminEntries
import zone.thewired.droid.signin.BrowserLauncher
import kotlin.test.Test

/** Checks how the app moves into, out of and past the admin panel's frontends screen. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, qualifiers = "w360dp-h2000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdminFrontendEntriesTest {
    /** Hosts the destinations. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The session the frontends screen reads: a server that knows one frontend, "pleroma-fe". */
    private val session =
        FakeAccountSession(TestDoubles.account("1").key).apply {
            admin.frontends.frontends = { Outcome.Success(listOf(AdminSamples.frontend("pleroma-fe"))) }
        }

    /** The `storageKey` of the account the screens are opened for. */
    private val key = session.account.storageKey

    /**
     * Shows the admin home through the admin panel's entries, with the app's own destinations, for an account that
     * has [capability].
     */
    private fun showAdminHome(capability: Capability = Capability.AdminFrontends) {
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

    /** The app's own frontends section leads to the server's frontends. */
    @Test
    fun `the frontends section opens the frontends screen`() {
        showAdminHome()
        compose.onNodeWithText("[frontends]").performClick()
        awaitText("pleroma-fe")
    }

    /** Back from the frontends screen returns to the admin home. */
    @Test
    fun `the frontends screen goes back to the admin home`() {
        showAdminHome()
        compose.onNodeWithText("[frontends]").performClick()
        awaitText("pleroma-fe")
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText("pleroma-fe").assertDoesNotExist()
        compose.onNodeWithText("[frontends]").assertIsDisplayed()
    }

    /** The section shows only to an account that may manage frontends. */
    @Test
    fun `the frontends section stays hidden without the capability`() {
        showAdminHome(capability = Capability.AdminReports)
        compose.onNodeWithText("[reports]").assertIsDisplayed()
        compose.onNodeWithText("[frontends]").assertDoesNotExist()
    }
}

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
