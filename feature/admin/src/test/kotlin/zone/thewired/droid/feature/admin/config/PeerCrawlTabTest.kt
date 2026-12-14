package zone.thewired.droid.feature.admin.config

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.ConnectedConfigField
import zone.thewired.droid.core.protocol.admin.PeerCrawlConfigField
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.ConfigSamples
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tests the connected crawl tab. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class PeerCrawlTabTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** A loaded config with every crawl setting, and no Connected mode. */
    private val loaded =
        ConfigUiState(snapshot = ConfigSamples.snapshot(PeerCrawlConfigField.entries), isLoading = false)

    @Test
    fun `every crawl field has exactly one row`() {
        assertEquals<List<ConfigField>>(PeerCrawlConfigField.entries, PEER_CRAWL_TAB.rows.map { it.field })
    }

    @Test
    fun `the crawl tab needs the Connected admin`() {
        assertFalse(PEER_CRAWL_TAB.title in visibleTitles(Capability.AdminConfig))
        assertTrue(PEER_CRAWL_TAB.title in visibleTitles(Capability.AdminConfig, Capability.AdminConnected))
    }

    @Test
    fun `crawl rows are editable only in crawl mode`() {
        val fields: List<ConfigField> = PeerCrawlConfigField.entries + listOf(ConnectedConfigField.Mode)
        val answered = loaded.copy(snapshot = ConfigSamples.snapshot(fields))
        val crawling = answered.copy(drafts = mapOf(ConnectedConfigField.Mode to ConfigValue.Text("crawl")))
        val passive = answered.copy(drafts = mapOf(ConnectedConfigField.Mode to ConfigValue.Text("passive")))
        val rows = PEER_CRAWL_TAB.rows

        assertTrue(rows.all { crawling.isEnabled(it) })
        assertFalse(rows.any { passive.isEnabled(it) })
        assertTrue(rows.all { loaded.isEnabled(it) })
    }

    @Test
    fun `a refused crawl value shows the server's reason`() {
        val reason = "hourly_budget must be an integer between 0 and 10000"

        render(loaded.copy(error = SessionError.Server(422, reason)))

        compose.onNodeWithText("the server refused that: $reason").assertIsDisplayed()
    }

    @Test
    fun `the connected crawl tab renders`() {
        render(loaded)

        compose.onNodeWithText("connected crawl").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/Config_connected_crawl.png")
    }

    /** The titles of the tabs an account with [capabilities] sees over the crawl settings. */
    private fun visibleTitles(vararg capabilities: Capability): List<Int> =
        CONFIG_TABS
            .visibleFor(ConfigSamples.snapshot(PeerCrawlConfigField.entries), Capabilities(capabilities.toSet()))
            .map { it.title }

    /** Draws the crawl tab holding [state], for an admin of a server that runs the crawl. */
    private fun render(state: ConfigUiState) {
        val capabilities = Capabilities(setOf(Capability.AdminConfig, Capability.AdminConnected))
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(LocalAccountCapabilities provides capabilities) {
                    ConfigScreen(
                        state = state,
                        handle = "@admin@wired.example",
                        actions = ConfigActions(),
                        tabs = ConfigTabList(listOf(PEER_CRAWL_TAB)),
                    )
                }
            }
        }
    }
}
