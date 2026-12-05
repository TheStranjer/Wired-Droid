package zone.thewired.droid.feature.notifications

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FollowRequestsScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val lain = account(id = "9", displayName = "Lain")
    private val alice = account(id = "10", displayName = "Alice")
    private val answered = mutableListOf<Pair<Author, FollowAnswer>>()
    private val opened = mutableListOf<Author>()

    private fun account(
        id: String,
        displayName: String,
    ): Author = SampleData.author(id).copy(displayName = displayName, avatarUrl = null, emojis = emptyList())

    private fun show(
        accounts: List<Author>,
        answers: Map<String, FollowAnswer> = emptyMap(),
    ) {
        val done = LoadState.NotLoading(endOfPaginationReached = true)
        val loaded = LoadStates(refresh = done, prepend = done, append = done)
        compose.setContent {
            val items = flowOf(PagingData.from(accounts, loaded)).collectAsLazyPagingItems()
            WiredTheme(ThemeName.Wired) {
                FollowRequestsScreen(
                    items = items,
                    answers = FollowAnswers(answers),
                    onAnswer = { author, answer -> answered += author to answer },
                    onOpenAccount = { opened += it },
                )
            }
        }
    }

    @Test
    fun `shows each waiting account with its answers`() {
        show(listOf(lain, alice))
        compose.onNodeWithText("> follow requests").assertIsDisplayed()
        compose.onNodeWithText("Lain", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Alice", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(lain.handle.toString(), useUnmergedTree = true).assertIsDisplayed()
        compose.onAllNodesWithText("[accept]").assertCountEquals(2)
        compose.onAllNodesWithText("[reject]").assertCountEquals(2)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `an answered request says how`() {
        show(listOf(lain), answers = mapOf(lain.id to FollowAnswer.Accepted))
        compose.onNodeWithText("accepted", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("accept").assertDoesNotExist()
    }

    @Test
    fun `tapping accept answers`() {
        show(listOf(lain))
        compose.onNodeWithContentDescription("accept").performClick()
        assertEquals(listOf(lain to FollowAnswer.Accepted), answered)
        assertEquals(emptyList(), opened)
    }

    @Test
    fun `tapping the account opens it`() {
        show(listOf(lain))
        compose.onNodeWithText("Lain", useUnmergedTree = true).performClick()
        assertEquals(listOf(lain), opened)
        assertEquals(emptyList(), answered)
    }

    @Test
    fun `shows a message when no one waits`() {
        show(emptyList())
        compose.onNodeWithText("nothing here yet").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `a blank display name shows the handle`() {
        val nameless = account(id = "9", displayName = "")
        show(listOf(nameless))
        compose.onAllNodesWithText(nameless.handle.toString(), useUnmergedTree = true).assertCountEquals(2)
    }
}
