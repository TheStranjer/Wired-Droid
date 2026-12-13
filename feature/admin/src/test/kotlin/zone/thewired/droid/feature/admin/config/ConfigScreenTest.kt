package zone.thewired.droid.feature.admin.config

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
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
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigKind
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.ConfigSamples
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.feature.admin.R
import kotlin.test.Test
import kotlin.test.assertEquals

/** What a server that keeps its config in a file is told. */
private const val FILE_ONLY = "this server keeps its config in a file, not in its database; change it there."

/** The title of the question before a restart. */
private const val QUESTION = "> restart the server?"

/** Tests what the config screen shows and asks for. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ConfigScreenTest {
    /** The fields the test tabs show. */
    private enum class Field(
        override val kind: ConfigKind,
    ) : ConfigField {
        Name(ConfigKind.Text),
        Open(ConfigKind.Flag),
        Invite(ConfigKind.Flag),
        Crawl(ConfigKind.Whole),
    }

    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** Two tabs, titled and labelled with strings the module has anyway. */
    private val tabs =
        listOf(
            ConfigTab(
                title = R.string.admin_section_users,
                rows =
                    listOf(
                        ConfigRow(Field.Name, R.string.admin_config_pair_name),
                        ConfigRow(Field.Open, R.string.admin_config_pair_domain),
                        ConfigRow(
                            field = Field.Invite,
                            label = R.string.admin_config_pair_reason,
                            parent = Field.Open,
                            isParentInverted = true,
                        ),
                    ),
            ),
            ConfigTab(
                title = R.string.admin_section_relays,
                rows = listOf(ConfigRow(Field.Crawl, R.string.admin_config_pair_pattern)),
            ),
        )

    /** The config with every field. */
    private val loaded = ConfigSamples.snapshot(Field.entries)

    /** What the screen shows; a test may swap it while the screen is up. */
    private var state by mutableStateOf(ConfigUiState(snapshot = loaded, isLoading = false))

    /** The theme the screen is drawn in; changing it redraws. */
    private var theme by mutableStateOf(ThemeName.Wired)

    /** What the screen asked for, in order. */
    private val calls = mutableListOf<String>()

    /** The edits the screen reported, in order. */
    private val edits = mutableListOf<Pair<ConfigField, ConfigValue>>()

    /** What the screen can ask for, each noted. */
    private val recording =
        ConfigActions(
            onBack = { calls += "back" },
            onEdit = { field, value -> edits += field to value },
            onReset = { calls += "reset $it" },
            onApply = { calls += "apply" },
            onDiscard = { calls += "discard" },
            onRestart = { calls += "restart" },
            onRetry = { calls += "retry" },
            onDismissError = { calls += "dismiss" },
        )

    /** Shows the screen holding [state], asking [actions] for what it needs. */
    private fun show(actions: ConfigActions = recording) {
        val capabilities = Capabilities(setOf(Capability.AdminConfig))
        compose.setContent {
            WiredTheme(theme) {
                CompositionLocalProvider(LocalAccountCapabilities provides capabilities) {
                    ConfigScreen(
                        state = state,
                        handle = "@lain@wired.example",
                        actions = actions,
                        tabs = ConfigTabList(tabs),
                    )
                }
            }
        }
    }

    /** Taps what says [text]. */
    private fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
    }

    /** A loaded state whose server waits for a restart. */
    private fun waiting(): ConfigUiState =
        ConfigUiState(snapshot = loaded.copy(isRebootNeeded = true), isLoading = false)

    /** A state without a config whose load ended in [error]. */
    private fun failed(error: SessionError): ConfigUiState = ConfigUiState(isLoading = false, error = error)

    @Test
    fun `the first tab's rows show`() {
        show()
        listOf("> instance config", "users", "relays", "name", "domain", "reason")
            .forEach { compose.onNodeWithText(it).assertIsDisplayed() }
        compose.onNodeWithText("pattern").assertDoesNotExist()
        compose.onNodeWithText("[apply]").assertDoesNotExist()
        compose.onNodeWithText("[restart]").assertDoesNotExist()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(listOf("back"), calls)
    }

    @Test
    fun `another tab opens when tapped`() {
        show()
        tap("relays")
        compose.onNodeWithText("pattern").assertIsDisplayed()
        compose.onNodeWithText("name").assertDoesNotExist()
    }

    @Test
    fun `a tab that goes away leaves the last one that stays`() {
        show()
        tap("relays")
        state = state.copy(snapshot = ConfigSamples.snapshot(listOf(Field.Name)))
        compose.waitForIdle()
        compose.onNodeWithText("name").assertIsDisplayed()
        compose.onNodeWithText("relays").assertDoesNotExist()
    }

    @Test
    fun `an edit reports the field and value`() {
        show()
        compose.onNodeWithContentDescription("reason").assertIsNotEnabled()
        compose.onNodeWithContentDescription("domain").performClick()
        assertEquals(listOf<Pair<ConfigField, ConfigValue>>(Field.Open to ConfigValue.Flag(false)), edits)
    }

    @Test
    fun `unsaved changes show the apply bar`() {
        state =
            state.copy(
                drafts = mapOf(Field.Name to ConfigValue.Text("new"), Field.Open to ConfigValue.Flag(false)),
            )
        show()
        compose.onNodeWithText("2 unsaved changes").assertIsDisplayed()
        tap("[apply]")
        tap("[discard]")
        assertEquals(listOf("apply", "discard"), calls)
    }

    @Test
    fun `nothing can be pressed while a change is on its way`() {
        state = waiting().copy(drafts = mapOf(Field.Name to ConfigValue.Text("new")), isBusy = true)
        show()
        compose.onNodeWithText("1 unsaved change").assertIsDisplayed()
        listOf("[apply]", "[discard]", "[restart]")
            .forEach { compose.onNodeWithText(it).assertIsNotEnabled() }
    }

    @Test
    fun `a stored field offers its default`() {
        val stored = loaded.settings.getValue(Field.Name).copy(isStored = true)
        state = state.copy(snapshot = loaded.copy(settings = loaded.settings + (Field.Name to stored)))
        show()
        tap("[use default]")
        assertEquals(listOf("reset Name"), calls)
    }

    @Test
    fun `the reboot banner asks before restarting`() {
        state = waiting()
        show()
        compose.onNodeWithText("some changes take effect after the server restarts.").assertIsDisplayed()
        tap("[restart]")
        compose.onNodeWithText(QUESTION).assertIsDisplayed()
        tap("[never mind]")
        compose.onNodeWithText(QUESTION).assertDoesNotExist()
        assertEquals(emptyList<String>(), calls)
        tap("[restart]")
        compose.onNode(hasText("[restart]") and hasAnyAncestor(isDialog())).performClick()
        compose.onNodeWithText(QUESTION).assertDoesNotExist()
        assertEquals(listOf("restart"), calls)
    }

    @Test
    fun `a file-kept config says where to change it`() {
        state = waiting().copy(error = SessionError.Unsupported(Capability.AdminConfig))
        show()
        compose.onNodeWithText(FILE_ONLY).assertIsDisplayed()
        listOf("users", "name", "[restart]")
            .forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    @Test
    fun `a refused change shows the server's reason`() {
        state = state.copy(error = SessionError.Server(422, "limit too high"))
        show()
        compose.onNodeWithText("the server refused that: limit too high").assertIsDisplayed()
        compose.onNodeWithText("[retry]").assertDoesNotExist()
        compose.onNodeWithText("name").assertIsDisplayed()
        tap("[dismiss]")
        assertEquals(listOf("dismiss"), calls)
    }

    @Test
    fun `a load failure offers a retry`() {
        state = failed(SessionError.Network("down"))
        show()
        compose.onNodeWithText("network").assertIsDisplayed()
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
        tap("[retry]")
        tap("[dismiss]")
        assertEquals(listOf("retry", "dismiss"), calls)
    }

    @Test
    fun `a server's other errors offer a retry`() {
        state = failed(SessionError.Server(500, "boom"))
        show()
        compose.onNodeWithText("server").assertIsDisplayed()
        tap("[retry]")
        assertEquals(listOf("retry"), calls)
    }

    @Test
    fun `a rate limit offers a retry`() {
        state = failed(SessionError.RateLimited(retryAfterSeconds = null))
        show()
        compose.onNodeWithText("rate limited").assertIsDisplayed()
        tap("[retry]")
        assertEquals(listOf("retry"), calls)
    }

    @Test
    fun `stays the same when its caller recomposes with the same inputs`() {
        var redraws by mutableIntStateOf(0)
        compose.setContent {
            WiredTheme {
                Column {
                    Text(text = "redraw $redraws")
                    ConfigScreen(state = state, handle = null, actions = recording)
                }
            }
        }
        redraws++
        compose.onNodeWithText("redraw 1").assertIsDisplayed()
        compose.onNodeWithText("nothing to configure here.").assertIsDisplayed()
    }

    @Test
    fun `loading shows a spinner`() {
        state = ConfigUiState()
        show()
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
        compose.onNodeWithText("users").assertDoesNotExist()
    }

    @Test
    fun `a server with none of the fields has nothing to configure`() {
        state = state.copy(snapshot = ConfigSamples.snapshot(emptyList()))
        show()
        compose.onNodeWithText("nothing to configure here.").assertIsDisplayed()
        compose.onNodeWithText("users").assertDoesNotExist()
    }

    @Test
    fun `the config screen renders`() {
        state = waiting().copy(drafts = mapOf(Field.Name to ConfigValue.Text("new")))
        show(ConfigActions())
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/Config_${next.name}.png")
        }
    }

    @Test
    fun `the restart question renders`() {
        state = waiting()
        show(ConfigActions())
        tap("[restart]")
        compose.onNode(isDialog()).captureRoboImage("build/outputs/roborazzi/Config_restart.png")
    }

    @Test
    fun `the file-kept message renders`() {
        state = failed(SessionError.Unsupported(Capability.AdminConfig))
        show(ConfigActions())
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/Config_file_only.png")
    }
}
