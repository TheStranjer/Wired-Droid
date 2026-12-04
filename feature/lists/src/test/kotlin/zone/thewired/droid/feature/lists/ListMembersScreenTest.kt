package zone.thewired.droid.feature.lists

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.feature.lists.ListsFixtures.ada
import zone.thewired.droid.feature.lists.ListsFixtures.bob
import zone.thewired.droid.feature.lists.ListsFixtures.carol
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListMembersScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val calls = mutableListOf<String>()
    private val added = mutableListOf<Author>()

    private val actions =
        ListMembersActions(
            onBack = { calls += "back" },
            onSearch = { calls += "search" },
            onAdd = { added += it },
            onRemove = { calls += "remove $it" },
            onOpenProfile = { calls += "open $it" },
            onDismissError = { calls += "dismiss" },
        )

    private fun show(
        state: ListMembersUiState = ListMembersUiState(suggestions = listOf(carol)),
        shown: List<Author> = listOf(ada, bob),
    ) {
        val done = LoadState.NotLoading(endOfPaginationReached = true)
        val data = PagingData.from(shown, sourceLoadStates = LoadStates(done, done, done))
        compose.setContent {
            val members = flowOf(data).collectAsLazyPagingItems()
            WiredTheme {
                ListMembersScreen(
                    title = "friends",
                    state = state,
                    query = TextFieldState(),
                    members = members,
                    actions = actions,
                )
            }
        }
    }

    private fun click(name: String) {
        compose.onNodeWithContentDescription(name).performClick()
    }

    @Test
    fun `shows the members and the suggestions`() {
        show()
        compose.onNodeWithText("> friends").assertIsDisplayed()
        compose.onNodeWithText("> members").assertIsDisplayed()
        compose.onNodeWithText("Ada").assertIsDisplayed()
        compose.onNodeWithText("Bob").assertIsDisplayed()
        compose.onNodeWithText("Carol").assertIsDisplayed()
        compose.onNodeWithText("> nobody on this list yet").assertDoesNotExist()
    }

    @Test
    fun `says when nobody is on the list`() {
        show(shown = emptyList())
        compose.onNodeWithText("> nobody on this list yet").assertIsDisplayed()
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
    }

    @Test
    fun `searches from the button and the keyboard`() {
        show()
        click("search")
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.waitForIdle()
        assertEquals(listOf("search", "search"), calls)
    }

    @Test
    fun `adds a suggestion`() {
        show()
        click("add")
        assertEquals(listOf(carol), added)
    }

    @Test
    fun `disables add while pending`() {
        show(state = ListMembersUiState(suggestions = listOf(carol), pendingIds = setOf("3")))
        compose.onNodeWithContentDescription("add").assertIsNotEnabled()
    }

    @Test
    fun `removes a member`() {
        show()
        compose.onAllNodesWithContentDescription("remove")[0].performClick()
        assertEquals(listOf("remove 1"), calls)
    }

    @Test
    fun `disables remove while pending`() {
        show(state = ListMembersUiState(pendingIds = setOf("1")))
        compose.onAllNodesWithContentDescription("remove")[0].assertIsNotEnabled()
    }

    @Test
    fun `opens a profile`() {
        show()
        compose.onNodeWithText("Ada").performClick()
        compose.onNodeWithText("Carol").performClick()
        assertEquals(listOf("open 1", "open 3"), calls)
    }

    @Test
    fun `shows an error with dismiss`() {
        show(state = ListMembersUiState(error = SessionError.NotFound))
        compose.onNodeWithContentDescription("retry").assertDoesNotExist()
        click("dismiss")
        click("back")
        assertEquals(listOf("dismiss", "back"), calls)
    }
}
