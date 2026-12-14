package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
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
import zone.thewired.droid.core.protocol.admin.ConnectedConfigField
import zone.thewired.droid.core.protocol.admin.InstanceConfigField
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.ConfigSamples
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.navigation.entries.adminEntries
import zone.thewired.droid.signin.BrowserLauncher
import kotlin.test.Test

/** Checks how the app moves into, out of and past the admin panel's Connected status screen. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, qualifiers = "w360dp-h2000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdminConnectedEntriesTest {
    /** Hosts the destinations. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The session the admin screens read: a server that reports its status and has a config. */
    private val session =
        FakeAccountSession(TestDoubles.account("1").key).apply {
            admin.connected.status = { Outcome.Success(AdminSamples.connectedStatus()) }
            admin.config.config = {
                Outcome.Success(
                    ConfigSamples.snapshot(InstanceConfigField.entries + ConnectedConfigField.entries),
                )
            }
        }

    /** The `storageKey` of the account the screens are opened for. */
    private val key = session.account.storageKey

    /**
     * Shows the admin home through the admin panel's entries, with the app's own destinations, for an account that
     * has [capabilities].
     */
    private fun showAdminHome(vararg capabilities: Capability = arrayOf(Capability.AdminConnected)) {
        val factories = AdminTestDoubles.factories(session, compose.log)
        compose.setContent {
            val stack = remember { mutableStateListOf<NavKey>(AdminHome(account = key)) }
            val navigator = remember { Navigator(stack) }
            WiredTheme {
                CompositionLocalProvider(LocalAccountCapabilities provides Capabilities(capabilities.toSet())) {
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

    /** The app's own connected section leads to the server's report. */
    @Test
    fun `the connected section opens the connected status screen`() {
        showAdminHome()
        compose.onNodeWithText("[connected]").performClick()
        awaitText(MODE_HEADING)
    }

    /** Back from the Connected status screen returns to the admin home. */
    @Test
    fun `the connected status screen goes back to the admin home`() {
        showAdminHome()
        compose.onNodeWithText("[connected]").performClick()
        awaitText(MODE_HEADING)
        compose.onNodeWithContentDescription("back").performClick()
        compose.onNodeWithText(MODE_HEADING).assertDoesNotExist()
        compose.onNodeWithText("[connected]").assertIsDisplayed()
    }

    /** The section shows only to an account that may view the Connected status. */
    @Test
    fun `the connected section stays hidden without the capability`() {
        showAdminHome(Capability.AdminReports)
        compose.onNodeWithText("[reports]").assertIsDisplayed()
        compose.onNodeWithText("[connected]").assertDoesNotExist()
    }

    /** The status screen's change button leads to the config, on its connected tab. */
    @Test
    fun `change opens the instance config on its connected tab`() {
        showAdminHome(Capability.AdminConnected, Capability.AdminConfig)
        compose.onNodeWithText("[connected]").performClick()
        awaitText(MODE_HEADING)
        compose.onNodeWithText("[change]").performClick()
        awaitText("> instance config")
        compose.waitUntilAtLeastOneExists(
            hasText("how connected ranks", substring = true),
            timeoutMillis = WAIT_MILLIS,
        )
        compose.onNodeWithText("connected").assertIsSelected()
    }

    /** An account that may not open the instance config is offered no way to it. */
    @Test
    fun `there is no change button without the instance config`() {
        showAdminHome()
        compose.onNodeWithText("[connected]").performClick()
        awaitText(MODE_HEADING)
        compose.onNodeWithText("[change]").assertDoesNotExist()
    }
}

/** The heading of the report's first group. */
private const val MODE_HEADING = "> mode"

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
