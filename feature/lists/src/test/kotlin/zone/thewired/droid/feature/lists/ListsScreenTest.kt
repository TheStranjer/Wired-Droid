package zone.thewired.droid.feature.lists

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineList
import zone.thewired.droid.feature.lists.ListsFixtures.friends
import zone.thewired.droid.feature.lists.ListsFixtures.music
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListsScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val calls = mutableListOf<String>()
    private val opened = mutableListOf<TimelineList>()

    private val actions =
        ListsActions(
            onBack = { calls += "back" },
            onOpen = { opened += it },
            onCreate = { calls += "create" },
            onRename = { id, title -> calls += "rename $id $title" },
            onDelete = { calls += "delete $it" },
            onRetry = { calls += "retry" },
            onDismissError = { calls += "dismiss" },
        )

    private fun show(state: ListsUiState = ListsUiState(isLoading = false, lists = listOf(friends, music))) {
        compose.setContent {
            WiredTheme {
                ListsScreen(state = state, newTitle = TextFieldState(), actions = actions)
            }
        }
    }

    private fun click(name: String) {
        compose.onNodeWithContentDescription(name).performClick()
    }

    private fun clickFirst(name: String) {
        compose.onAllNodesWithContentDescription(name)[0].performClick()
    }

    private fun clickInDialog(name: String) {
        compose.onNode(hasContentDescription(name) and hasAnyAncestor(isDialog())).performClick()
    }

    @Test
    fun `shows the lists`() {
        show()
        compose.onNodeWithText("> lists").assertIsDisplayed()
        compose.onNodeWithContentDescription("friends").assertIsDisplayed()
        compose.onNodeWithContentDescription("music").assertIsDisplayed()
        compose.onNodeWithText("> no lists yet").assertDoesNotExist()
    }

    @Test
    fun `says when there are no lists`() {
        show(ListsUiState(isLoading = false))
        compose.onNodeWithText("> no lists yet").assertIsDisplayed()
    }

    @Test
    fun `does not say there are no lists while they load`() {
        show(ListsUiState())
        compose.onNodeWithText("> no lists yet").assertDoesNotExist()
    }

    @Test
    fun `creates a list`() {
        show()
        click("create")
        assertEquals(listOf("create"), calls)
    }

    @Test
    fun `disables create while working`() {
        show(ListsUiState(isLoading = false, isWorking = true))
        compose.onNodeWithContentDescription("create").assertIsNotEnabled()
    }

    @Test
    fun `opens a list`() {
        show()
        click("friends")
        assertEquals(listOf(TimelineList("7", "friends")), opened)
    }

    @Test
    fun `renames a list`() {
        show()
        clickFirst("rename")
        compose.onNodeWithText("> rename list").assertIsDisplayed()
        val field = compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog()))
        field.assertTextContains("friends")
        field.performTextReplacement("pals")
        click("save")
        assertEquals(listOf("rename 7 pals"), calls)
        compose.onNodeWithText("> rename list").assertDoesNotExist()
    }

    @Test
    fun `cancels a rename without a call`() {
        show()
        clickFirst("rename")
        click("cancel rename")
        compose.onNodeWithText("> rename list").assertDoesNotExist()
        assertEquals(emptyList(), calls)
    }

    @Test
    fun `asks before deleting`() {
        show()
        clickFirst("delete")
        compose.onNodeWithText("> delete this list?").assertIsDisplayed()
        compose.onNodeWithText("its members stay followed; only the list goes").assertIsDisplayed()
        click("keep")
        compose.onNodeWithText("> delete this list?").assertDoesNotExist()
        assertEquals(emptyList(), calls)
        clickFirst("delete")
        clickInDialog("delete")
        compose.onNodeWithText("> delete this list?").assertDoesNotExist()
        assertEquals(listOf("delete 7"), calls)
    }

    @Test
    fun `shows an error with retry and dismiss`() {
        show(ListsUiState(isLoading = false, error = SessionError.NotFound))
        click("retry")
        click("dismiss")
        assertEquals(listOf("retry", "dismiss"), calls)
    }

    @Test
    fun `goes back`() {
        show()
        click("back")
        assertEquals(listOf("back"), calls)
    }
}
