package zone.thewired.droid.feature.settings.filters

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithContentDescription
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
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.feature.settings.filters.FilterFixtures.now
import zone.thewired.droid.feature.settings.filters.FilterFixtures.politics
import zone.thewired.droid.feature.settings.filters.FilterFixtures.spoilers
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class FiltersScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val calls = mutableListOf<String>()

    private val actions =
        FiltersActions(
            onBack = { calls += "back" },
            onAdd = { calls += "add" },
            onEdit = { calls += "edit $it" },
            onDelete = { calls += "delete $it" },
            onRetry = { calls += "retry" },
            onDismissError = { calls += "dismiss" },
        )

    private fun show(state: FiltersUiState = FiltersUiState(isLoading = false, filters = listOf(spoilers, politics))) {
        compose.setContent {
            WiredTheme {
                FiltersScreen(state = state, actions = actions, now = now)
            }
        }
    }

    private fun click(name: String) {
        compose.onNodeWithContentDescription(name).performClick()
    }

    private fun clickFirst(name: String) {
        compose.onAllNodesWithContentDescription(name)[0].performClick()
    }

    @Test
    fun `lists each filter with its keyword count, places and action`() {
        show()
        val first = listOf("spoilers", "2 keywords", "home and lists", "public timelines", "collapse")
        val second = listOf("politics", "1 keyword", "notifications", "hide", "expired")
        (first + second).forEach { compose.onNodeWithText(it).assertIsDisplayed() }
        compose.onNodeWithText("> no filters yet").assertDoesNotExist()
    }

    @Test
    fun `says when there are no filters`() {
        show(FiltersUiState(isLoading = false))
        compose.onNodeWithText("> no filters yet").assertIsDisplayed()
    }

    @Test
    fun `does not say there are no filters while they load`() {
        show(FiltersUiState())
        compose.onNodeWithText("> no filters yet").assertDoesNotExist()
    }

    @Test
    fun `says when the server applies only hiding filters`() {
        show(FiltersUiState(isLoading = false, hasFilterGroups = false))
        val note = "this server applies only filters that hide posts, one word or phrase each"
        compose.onNodeWithText(note).assertIsDisplayed()
    }

    @Test
    fun `shows an error with retry and dismiss`() {
        show(FiltersUiState(isLoading = false, error = SessionError.NotFound))
        compose.onNodeWithText("not found").assertIsDisplayed()
        click("retry")
        click("dismiss")
        assertEquals(listOf("retry", "dismiss"), calls)
    }

    @Test
    fun `edits a filter`() {
        show()
        clickFirst("edit")
        assertEquals(listOf("edit 12"), calls)
    }

    @Test
    fun `asks before deleting`() {
        show()
        clickFirst("delete")
        compose.onNodeWithText("delete this filter?").assertIsDisplayed()
        compose.onNodeWithText("posts it hides or collapses will show again").assertIsDisplayed()
        click("keep")
        compose.onNodeWithText("delete this filter?").assertDoesNotExist()
        assertEquals(emptyList(), calls)
        clickFirst("delete")
        compose.onNode(hasContentDescription("delete") and hasAnyAncestor(isDialog())).performClick()
        compose.onNodeWithText("delete this filter?").assertDoesNotExist()
        assertEquals(listOf("delete 12"), calls)
    }

    @Test
    fun `adds a filter`() {
        show()
        click("add filter")
        assertEquals(listOf("add"), calls)
    }

    @Test
    fun `goes back`() {
        show()
        click("back")
        assertEquals(listOf("back"), calls)
    }
}
