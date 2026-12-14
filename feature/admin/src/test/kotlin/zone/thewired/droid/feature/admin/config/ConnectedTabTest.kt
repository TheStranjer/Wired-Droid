package zone.thewired.droid.feature.admin.config

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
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
import zone.thewired.droid.core.protocol.admin.ConnectedConfigField
import zone.thewired.droid.core.protocol.admin.InstanceConfigField
import zone.thewired.droid.core.testing.ConfigSamples
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** How the mode row's label starts. */
private const val MODE_LABEL = "how connected ranks"

/** Tests the connected tab. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ConnectedTabTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** A loaded config with every Connected setting. */
    private val loaded =
        ConfigUiState(snapshot = ConfigSamples.snapshot(ConnectedConfigField.entries), isLoading = false)

    @Test
    fun `every connected field has exactly one row`() {
        assertEquals<List<ConfigField>>(ConnectedConfigField.entries, CONNECTED_TAB.rows.map { it.field })
    }

    @Test
    fun `the connected tab needs the Connected admin`() {
        assertFalse(CONNECTED_TAB.title in visibleTitles(Capability.AdminConfig))
        assertTrue(CONNECTED_TAB.title in visibleTitles(Capability.AdminConfig, Capability.AdminConnected))
    }

    @Test
    fun `the connected tab comes before the crawl tab`() {
        assertEquals(CONFIG_TABS.indexOf(PEER_CRAWL_TAB) - 1, CONFIG_TABS.indexOf(CONNECTED_TAB))
    }

    @Test
    fun `the connected tab renders`() {
        render(loaded)

        compose.onNodeWithText("connected").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/Config_connected.png")
    }

    @Test
    fun `opening on the connected tab selects it`() {
        openOnConnected(Capability.AdminConfig, Capability.AdminConnected)

        compose.onNodeWithText("connected").assertIsSelected()
        compose.onNodeWithText(MODE_LABEL, substring = true).assertIsDisplayed()
    }

    @Test
    fun `without the Connected admin the first tab is selected`() {
        openOnConnected(Capability.AdminConfig)

        compose.onNodeWithText("instance").assertIsSelected()
        compose.onNodeWithText("connected").assertDoesNotExist()
    }

    @Test
    fun `a tab picked after opening on the connected tab stays picked`() {
        openOnConnected(Capability.AdminConfig, Capability.AdminConnected)

        compose.onNodeWithText("instance").performClick()

        compose.onNodeWithText("instance").assertIsSelected()
        compose.onNodeWithText(MODE_LABEL, substring = true).assertDoesNotExist()
    }

    /**
     * Opens the screen on its connected tab, for an account with [capabilities]. The server answers the instance
     * settings and only some of the Connected ones.
     */
    private fun openOnConnected(vararg capabilities: Capability) {
        val fields: List<ConfigField> = InstanceConfigField.entries + ConnectedConfigField.Mode
        val state = ConfigUiState(snapshot = ConfigSamples.snapshot(fields), isLoading = false)
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(LocalAccountCapabilities provides Capabilities(capabilities.toSet())) {
                    ConfigScreen(
                        state = state,
                        handle = "@admin@wired.example",
                        actions = ConfigActions(),
                        tabs = ConfigTabList(listOf(INSTANCE_TAB, CONNECTED_TAB)),
                        isOpenedOnConnected = true,
                    )
                }
            }
        }
    }

    /** The titles of the tabs an account with [capabilities] sees over the Connected settings. */
    private fun visibleTitles(vararg capabilities: Capability): List<Int> =
        CONFIG_TABS
            .visibleFor(ConfigSamples.snapshot(ConnectedConfigField.entries), Capabilities(capabilities.toSet()))
            .map { it.title }

    /** Draws the connected tab holding [state], for an admin of a server with the Connected settings. */
    private fun render(state: ConfigUiState) {
        val capabilities = Capabilities(setOf(Capability.AdminConfig, Capability.AdminConnected))
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(LocalAccountCapabilities provides capabilities) {
                    ConfigScreen(
                        state = state,
                        handle = "@admin@wired.example",
                        actions = ConfigActions(),
                        tabs = ConfigTabList(listOf(CONNECTED_TAB)),
                    )
                }
            }
        }
    }
}
