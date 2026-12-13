package zone.thewired.droid.feature.admin.log

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminLogEntry
import zone.thewired.droid.core.testing.AdminSamples
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests what the moderation log shows and asks for. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ModerationLogScreenTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** How many times the screen asked to search. */
    private var searches = 0

    /** How many times the screen asked to leave. */
    private var backs = 0

    /** Counts what the screen asks for. */
    private val actions = ModerationLogActions(onBack = { backs++ }, onSearch = { searches++ })

    /** Shows the log of [shown], narrowed by [search]. */
    private fun show(
        shown: List<AdminLogEntry> = listOf(AdminSamples.logEntry("1")),
        search: String? = null,
    ) {
        val data = ModerationLogFixtures.loaded(shown)
        val searchField = TextFieldState()
        compose.setContent {
            val entries = data.collectAsLazyPagingItems()
            WiredTheme {
                ModerationLogScreen(
                    account = "@lain@wired.example",
                    search = search,
                    searchField = searchField,
                    entries = entries,
                    actions = actions,
                )
            }
        }
    }

    @Test
    fun `lists the entries under the header`() {
        show()
        compose.onNodeWithText("> moderation log").assertIsDisplayed()
        compose.onNodeWithText("@admin deactivated users: @spammer").assertIsDisplayed()
        compose.onNodeWithText("by @admin").assertIsDisplayed()
        compose.onNodeWithText("nothing logged yet.").assertDoesNotExist()
    }

    @Test
    fun `shows each entry with who did it`() {
        // The row on its own, because it takes the time to count from.
        compose.setContent {
            WiredTheme {
                LogEntryRow(entry = AdminSamples.logEntry("1"), now = ModerationLogFixtures.now)
            }
        }
        compose.onNodeWithText("@admin deactivated users: @spammer").assertIsDisplayed()
        compose.onNodeWithText("by @admin").assertIsDisplayed()
        compose.onNodeWithText("1h").assertIsDisplayed()
    }

    @Test
    fun `an entry without an actor leaves the name out`() {
        show(listOf(AdminSamples.logEntry("2").copy(actor = null)))
        compose.onNodeWithText("@admin deactivated users: @spammer").assertIsDisplayed()
        compose.onNodeWithText("by @", substring = true).assertDoesNotExist()
    }

    @Test
    fun `searching goes to the view model`() {
        show()
        compose.onNodeWithText("[search]").performClick()
        assertEquals(1, searches)
    }

    @Test
    fun `an empty log says so`() {
        show(shown = emptyList())
        compose.onNodeWithText("nothing logged yet.").assertIsDisplayed()
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
    }

    @Test
    fun `an empty search result says so`() {
        show(shown = emptyList(), search = "x")
        compose.onNodeWithText("nothing in the log matches.").assertIsDisplayed()
        compose.onNodeWithText("nothing logged yet.").assertDoesNotExist()
    }

    @Test
    fun `back leaves`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, backs)
    }
}
