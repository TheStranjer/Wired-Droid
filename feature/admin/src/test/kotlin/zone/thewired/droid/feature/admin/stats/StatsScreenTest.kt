package zone.thewired.droid.feature.admin.stats

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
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
import zone.thewired.droid.core.protocol.admin.AdminStat
import zone.thewired.droid.core.protocol.admin.AdminStatKind
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.AdminSamples
import java.text.NumberFormat
import kotlin.test.Test
import kotlin.test.assertEquals

/** The heading of the all-time post counts. */
private const val POSTS = "> posts on this server"

/** The heading of the numbers that cover the period. */
private const val PERIOD = "> last 30 days"

/** What a screen with no numbers says. */
private const val EMPTY = "this server shares no stats."

/** Tests what the stats screen shows and asks for. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class StatsScreenTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** What the screen asked for, in order. */
    private val asked = mutableListOf<String>()

    /** What the screen is shown. */
    private var shown by mutableStateOf(StatsUiState())

    /** Shows the screen as [state] holds it. */
    private fun show(state: StatsUiState) {
        shown = state
        compose.setContent {
            WiredTheme {
                StatsScreen(
                    account = "@lain@wired.example",
                    state = shown,
                    onBack = { asked += "back" },
                    onRefresh = { asked += "refresh" },
                )
            }
        }
    }

    /** Shows the screen loaded with [stats]. */
    private fun showLoaded(stats: List<AdminStat>) {
        show(StatsUiState(stats = stats, isLoading = false))
    }

    /** Checks that the row labelled [label] shows [value]. */
    private fun assertRow(
        label: String,
        value: String,
    ) {
        compose.onNodeWithText(label).assertIsDisplayed().assert(hasText(value))
    }

    @Test
    fun `groups all-time post counts and the period`() {
        showLoaded(AdminSamples.stats())
        compose.onNodeWithText("> stats").assertIsDisplayed()
        compose.onNodeWithText(POSTS).assertIsDisplayed()
        assertRow("public", "120")
        assertRow("direct", "4")
        compose.onNodeWithText(PERIOD).assertIsDisplayed()
        assertRow("active users", "23")
        compose.onNodeWithText(EMPTY).assertDoesNotExist()
    }

    @Test
    fun `a group the server did not send is left out`() {
        showLoaded(listOf(AdminStat(AdminStatKind.ActiveUsers, 5)))
        compose.onNodeWithText(PERIOD).assertIsDisplayed()
        compose.onNodeWithText(POSTS).assertDoesNotExist()
    }

    @Test
    fun `large numbers are grouped`() {
        showLoaded(listOf(AdminStat(AdminStatKind.PublicPosts, 1_234_567)))
        assertRow("public", NumberFormat.getIntegerInstance().format(1_234_567))
        compose.onNodeWithText(PERIOD).assertDoesNotExist()
    }

    @Test
    fun `every kind has a label`() {
        showLoaded(AdminStatKind.entries.mapIndexed { index, kind -> AdminStat(kind, index + 100L) })
        val labels =
            listOf(
                "public",
                "unlisted",
                "followers only",
                "direct",
                "active users",
                "new sign-ups",
                "interactions",
                "reports filed",
                "reports resolved",
            )
        labels.forEachIndexed { index, label -> assertRow(label, (index + 100).toString()) }
    }

    @Test
    fun `a server with no numbers says so`() {
        showLoaded(emptyList())
        compose.onNodeWithText(EMPTY).assertIsDisplayed()
        compose.onNodeWithText(POSTS).assertDoesNotExist()
        compose.onNodeWithText(PERIOD).assertDoesNotExist()
    }

    @Test
    fun `a loading screen does not call the server empty and holds the refresh`() {
        show(StatsUiState())
        compose.onNodeWithText(EMPTY).assertDoesNotExist()
        compose.onNodeWithText("[refresh]").assertIsNotEnabled()
    }

    @Test
    fun `refresh and retry reload`() {
        showLoaded(AdminSamples.stats())
        compose.onNodeWithText("[refresh]").performClick()
        assertEquals(listOf("refresh"), asked)
        shown = StatsUiState(isLoading = false, error = SessionError.Forbidden)
        compose.onNodeWithText("not allowed").assertIsDisplayed()
        compose.onNodeWithText(EMPTY).assertDoesNotExist()
        compose.onNodeWithText("[retry]").performClick()
        assertEquals(listOf("refresh", "refresh"), asked)
    }

    @Test
    fun `back leaves`() {
        showLoaded(emptyList())
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(listOf("back"), asked)
    }
}
