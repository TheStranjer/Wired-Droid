package zone.thewired.droid.feature.admin.connected

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.ConnectedStatus
import zone.thewired.droid.core.protocol.session.SessionError
import java.text.NumberFormat
import kotlin.test.Test
import kotlin.test.assertEquals

/** The heading of the learning group. */
private const val LEARNING = "> learning"

/** The heading of the discovery group. */
private const val DISCOVERY = "> discovery"

/** What a screen with no report says. */
private const val EMPTY = "this server reports no connected status."

/** Tests what the Connected status screen shows and asks for. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h2400dp")
class ConnectedStatusScreenTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** What the screen asked for, in order. */
    private val asked = mutableListOf<String>()

    /** What the screen is shown. */
    private var shown by mutableStateOf(ConnectedStatusUiState())

    /** Shows the screen as [state] holds it. */
    private fun show(state: ConnectedStatusUiState) {
        shown = state
        compose.setContent {
            WiredTheme {
                ConnectedStatusScreen(
                    account = "@lain@wired.example",
                    state = shown,
                    onBack = { asked += "back" },
                    onRefresh = { asked += "refresh" },
                )
            }
        }
    }

    /** Shows the screen loaded with [status]. */
    private fun showLoaded(status: ConnectedStatus?) {
        show(ConnectedStatusUiState(status = status, isLoading = false))
    }

    /** Checks that a row labelled [label] shows [value]; the first one, when both models have such a row. */
    private fun assertRow(
        label: String,
        value: String,
    ) {
        compose.onAllNodes(hasText(label) and hasText(value)).onFirst().assertIsDisplayed()
    }

    /** Checks that [count] rows are labelled [label]. */
    private fun assertRows(
        label: String,
        count: Int,
    ) {
        compose.onAllNodesWithText(label).assertCountEquals(count)
    }

    @Test
    fun `shows every group of a full report`() {
        showLoaded(ConnectedStatusFixtures.full)
        compose.onNodeWithText("> connected").assertIsDisplayed()
        compose.onNodeWithText("> mode").assertIsDisplayed()
        assertRow("mode", "passive: ranks what federation brings")
        compose.onNodeWithText("> text model").assertIsDisplayed()
        assertRow("set up", "yes")
        assertRow("model", "3f2a9c")
        assertRow("posts compared", NumberFormat.getIntegerInstance().format(1234))
        assertRow("last run", "2026-12-13 10:00 UTC")
        assertRow("posts in last run", "256")
        assertRow("took", "${NumberFormat.getIntegerInstance().format(8123)} ms")
        assertRow("peak memory", "597 MB")
        compose.onNodeWithText("> image model").assertIsDisplayed()
        assertRow("switched on", "no")
        assertRow("model", "c41d8e2b9a7f")
        assertRow("error", "out of memory")
        assertRows("error", 1)
        compose.onNodeWithText(LEARNING).assertIsDisplayed()
        assertRow("learned ranking", "on")
        assertRow("active model", "2026-12-12 03:00 UTC")
        assertRow("rows", NumberFormat.getIntegerInstance().format(4821))
        assertRow("AUC", "0.71 vs 0.66 hand-tuned")
        assertRow("last training", "2026-12-13 03:00 UTC")
        assertRow("AUC", "0.64 vs 0.67 hand-tuned")
        assertRow("activated", "no")
        assertRows("activated", 1)
        compose.onNodeWithText(DISCOVERY).assertIsDisplayed()
        assertRow("follows from connected, last 30 days", "12")
        compose.onNodeWithText(EMPTY).assertDoesNotExist()
    }

    @Test
    fun `a report from before learning has no learning or discovery group`() {
        showLoaded(ConnectedStatusFixtures.early)
        compose.onNodeWithText("> text model").assertIsDisplayed()
        compose.onNodeWithText(LEARNING).assertDoesNotExist()
        compose.onNodeWithText(DISCOVERY).assertDoesNotExist()
    }

    @Test
    fun `a model without a run shows no run rows`() {
        showLoaded(ConnectedStatusFixtures.early)
        assertRow("model", "none")
        assertRows("set up", 2)
        assertRows("last run", 1)
        assertRows("peak memory", 1)
        assertRows("error", 0)
    }

    @Test
    fun `a memory the server did not measure says so`() {
        showLoaded(ConnectedStatusFixtures.full)
        assertRow("peak memory", "not measured")
    }

    @Test
    fun `an unknown mode shows as the server named it`() {
        showLoaded(ConnectedStatusFixtures.early.copy(mode = "psychic"))
        assertRow("mode", "psychic")
    }

    @Test
    fun `every known mode is put in words`() {
        showLoaded(ConnectedStatusFixtures.early.copy(mode = "off"))
        assertRow("mode", "off: no ranking")
        shown = ConnectedStatusUiState(status = ConnectedStatusFixtures.early.copy(mode = "crawl"), isLoading = false)
        assertRow("mode", "crawl: also fetches from other servers")
    }

    @Test
    fun `learning switched off with no model says none`() {
        val full = ConnectedStatusFixtures.full
        val learning = full.learning?.copy(isEnabled = false, activeModel = null, lastTraining = null)
        showLoaded(full.copy(learning = learning))
        assertRow("learned ranking", "off")
        assertRow("active model", "none")
        assertRow("last training", "none")
        assertRows("rows", 0)
    }

    @Test
    fun `a server with no report says so`() {
        showLoaded(null)
        compose.onNodeWithText(EMPTY).assertIsDisplayed()
        compose.onNodeWithText("> mode").assertDoesNotExist()
    }

    @Test
    fun `a loading screen does not call the server empty and holds the refresh`() {
        show(ConnectedStatusUiState())
        compose.onNodeWithText(EMPTY).assertDoesNotExist()
        compose.onNodeWithText("[refresh]").assertIsNotEnabled()
    }

    @Test
    fun `refresh and retry reload`() {
        showLoaded(ConnectedStatusFixtures.full)
        compose.onNodeWithText("[refresh]").performClick()
        assertEquals(listOf("refresh"), asked)
        shown = ConnectedStatusUiState(isLoading = false, error = SessionError.Forbidden)
        compose.onNodeWithText("not allowed").assertIsDisplayed()
        compose.onNodeWithText(EMPTY).assertDoesNotExist()
        compose.onNodeWithText("[retry]").performClick()
        assertEquals(listOf("refresh", "refresh"), asked)
    }

    @Test
    fun `the mode can be changed when the screen is given a way`() {
        compose.setContent {
            WiredTheme {
                ConnectedStatusScreen(
                    account = "@lain@wired.example",
                    state = ConnectedStatusUiState(status = ConnectedStatusFixtures.full, isLoading = false),
                    onBack = {},
                    onRefresh = {},
                    onChangeSettings = { asked += "change" },
                )
            }
        }
        compose.onNodeWithText("[change]").performClick()
        assertEquals(listOf("change"), asked)
    }

    @Test
    fun `there is no change button without a way to change`() {
        showLoaded(ConnectedStatusFixtures.full)
        compose.onNodeWithText("> mode").assertIsDisplayed()
        compose.onNodeWithText("[change]").assertDoesNotExist()
    }

    @Test
    fun `back leaves`() {
        showLoaded(null)
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(listOf("back"), asked)
    }
}
