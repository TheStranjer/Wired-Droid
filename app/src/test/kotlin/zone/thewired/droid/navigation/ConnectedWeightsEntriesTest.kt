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
import androidx.compose.ui.test.performScrollTo
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.ConnectedTestDoubles.connectedWeightsViewModelFactory
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.settingsViewModelFactory
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.navigation.entries.connectedWeightsEntry
import zone.thewired.droid.navigation.entries.settingsEntry
import kotlin.test.Test

/** The way from the settings to the Connected weights and back. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ConnectedWeightsEntriesTest {
    /** The Compose rule, which reports what was going on when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** What an account on a server with a Connected timeline can do. */
    private val connected = Capabilities(setOf(Capability.ConnectedTimeline))

    /** The session whose weights the screen shows. */
    private val session = FakeAccountSession(account("1").key, connected)

    /** Shows [key], over [root] when given, through the settings' and the weights' entries. */
    private fun showEntry(
        key: NavKey,
        root: NavKey? = null,
        activeAccount: String? = null,
        capabilities: Capabilities = connected,
    ) {
        val settingsFactory = settingsViewModelFactory()
        val weightsFactory = connectedWeightsViewModelFactory(session, compose.log)
        compose.setContent {
            val backStack = remember { mutableStateListOf(*listOfNotNull(root, key).toTypedArray()) }
            val navigator = remember { Navigator(backStack) }
            CompositionLocalProvider(LocalAccountCapabilities provides capabilities) {
                WiredTheme {
                    NavDisplay(
                        backStack = backStack,
                        onBack = navigator::back,
                        entryProvider =
                            entryProvider<NavKey> {
                                settingsEntry(navigator, settingsFactory, activeAccount)
                                connectedWeightsEntry(navigator, weightsFactory, handle = null)
                            },
                    )
                }
            }
        }
    }

    /** Waits for the loaded weights to show. */
    private fun waitForWeights() {
        compose.waitUntilAtLeastOneExists(hasText("×1.5"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `settings opens the active account's connected weights`() {
        showEntry(Settings, activeAccount = "key")
        compose.onNodeWithContentDescription("connected timeline").performScrollTo().performClick()
        waitForWeights()
        compose.onNodeWithText("×1.5").assertIsDisplayed()
    }

    @Test
    fun `settings offers no connected weights where the server has none`() {
        showEntry(Settings, activeAccount = "key", capabilities = Capabilities.NONE)
        compose.onNodeWithText("> theme").assertIsDisplayed()
        compose.onNodeWithContentDescription("connected timeline").assertDoesNotExist()
    }

    @Test
    fun `settings without an active account offers no connected weights`() {
        showEntry(Settings)
        compose.onNodeWithText("> theme").assertIsDisplayed()
        compose.onNodeWithContentDescription("connected timeline").assertDoesNotExist()
    }

    @Test
    fun `the weights screen goes back`() {
        showEntry(ConnectedWeights(account = "key"), root = Settings, activeAccount = "key")
        waitForWeights()
        compose.onNodeWithContentDescription("back").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("×1.5").assertDoesNotExist()
        compose.onNodeWithContentDescription("connected timeline").performScrollTo().assertIsDisplayed()
    }
}

/** How long a test lets a view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
