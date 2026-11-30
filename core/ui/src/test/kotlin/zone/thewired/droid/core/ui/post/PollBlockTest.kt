package zone.thewired.droid.core.ui.post

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.PollOption
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PollBlockTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val actions = mutableListOf<PostAction>()

    private fun show(poll: Poll) {
        compose.setContent { WiredTheme { PollBlock(poll = poll, onAction = { actions += it }) } }
    }

    @Test
    fun `selecting an option then voting sends its index`() {
        show(PostFixtures.poll())

        compose.onNodeWithText("beta").performClick()
        compose.onNodeWithContentDescription("vote").performClick()

        assertEquals(listOf<PostAction>(PostAction.Vote(listOf(1))), actions)
    }

    @Test
    fun `a single choice poll keeps only the last option selected`() {
        show(PostFixtures.poll())

        compose.onNodeWithText("alpha").performClick()
        compose.onNodeWithText("gamma").performClick()
        compose.onNodeWithContentDescription("vote").performClick()

        compose.onNodeWithText("alpha").assertIsNotSelected()
        assertEquals(listOf<PostAction>(PostAction.Vote(listOf(2))), actions)
    }

    @Test
    fun `a multiple choice poll sends every selected index in order`() {
        show(PostFixtures.poll(isMultipleChoice = true))

        compose.onNodeWithText("gamma").performClick()
        compose.onNodeWithText("alpha").performClick()
        compose.onNodeWithText("beta").performClick()
        compose.onNodeWithText("beta").performClick()
        compose.onNodeWithText("alpha").assertIsOn()
        compose.onNodeWithText("beta").assertIsOff()
        compose.onNodeWithContentDescription("vote").performClick()

        assertEquals(listOf<PostAction>(PostAction.Vote(listOf(0, 2))), actions)
    }

    @Test
    fun `the vote button is off until an option is selected`() {
        show(PostFixtures.poll())

        compose.onNodeWithContentDescription("vote").assertIsNotEnabled().performClick()

        assertEquals(emptyList(), actions)
    }

    @Test
    fun `a voted poll shows shares and no vote button`() {
        show(PostFixtures.poll(counts = listOf(6, 3, 1)).copy(hasVoted = true, ownVotes = listOf(0)))

        compose.onNodeWithText("60%").assertIsDisplayed()
        compose.onNodeWithText("30%").assertIsDisplayed()
        compose.onNodeWithText("10%").assertIsDisplayed()
        compose.onNodeWithContentDescription("vote").assertDoesNotExist()
        compose.onNodeWithText("poll closed").assertDoesNotExist()
    }

    @Test
    fun `a closed poll says so and cannot be voted in`() {
        show(PostFixtures.poll(counts = listOf(1, 1, 0)).copy(isExpired = true))

        compose.onNodeWithText("poll closed").assertIsDisplayed()
        compose.onNodeWithContentDescription("vote").assertDoesNotExist()
        compose.onNodeWithText("alpha").performClick()
        assertEquals(emptyList(), actions)
    }

    @Test
    fun `hidden counts show no percentages`() {
        show(PostFixtures.poll())

        compose.onAllNodesWithText("%", substring = true).assertCountEquals(0)
    }

    @Test
    fun `shares are rounded and capped`() {
        val poll = PostFixtures.poll(counts = listOf(1, 2, 0))

        assertEquals(33, pollShare(poll.options[0], poll))
        assertEquals(67, pollShare(poll.options[1], poll))
        assertEquals(100, pollShare(PollOption(title = "x", votesCount = 9), poll))
    }

    @Test
    fun `a share is zero without votes and absent without a count`() {
        val empty = PostFixtures.poll(counts = listOf(0, 0, 0))

        assertEquals(0, pollShare(empty.options[0], empty))
        assertNull(pollShare(PollOption(title = "x", votesCount = null), empty))
    }
}
