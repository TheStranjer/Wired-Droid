package zone.thewired.droid.core.ui.post

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.ConnectedReason
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
class ConnectedReasonLineTest {
    @get:Rule
    val compose = WiredComposeRule()

    private fun show(reasons: List<ConnectedReason>) {
        compose.setContent {
            WiredTheme {
                PostCard(
                    post = PostFixtures.post().copy(connectedReasons = reasons),
                    now = PostFixtures.now,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun `names the first two reasons`() {
        show(listOf(ConnectedReason.SocialProof(3), ConnectedReason.Tag("frieren"), ConnectedReason.Followed))
        compose.onNodeWithText("> 3 accounts you follow engaged with this · #frieren").assertIsDisplayed()
        compose.onNodeWithText("you follow them", substring = true).assertDoesNotExist()
    }

    @Test
    fun `says one account in the singular`() {
        show(listOf(ConnectedReason.SocialProof(1)))
        compose.onNodeWithText("> 1 account you follow engaged with this").assertIsDisplayed()
    }

    @Test
    fun `says where a post trends`() {
        show(listOf(ConnectedReason.Trending("poster.place"), ConnectedReason.Trending(null)))
        compose.onNodeWithText("> trending on poster.place · trending here").assertIsDisplayed()
    }

    @Test
    fun `names the reasons without values`() {
        show(listOf(ConnectedReason.Followed, ConnectedReason.Affinity))
        compose.onNodeWithText("> you follow them · you often talk with them").assertIsDisplayed()
    }

    @Test
    fun `names exploration and new voices`() {
        show(listOf(ConnectedReason.Exploration, ConnectedReason.NewAuthor))
        compose.onNodeWithText("> something new · a new voice").assertIsDisplayed()
    }

    @Test
    fun `says a similar post is like what the reader likes`() {
        show(listOf(ConnectedReason.Similar))
        compose.onNodeWithText("> similar to what you like").assertIsDisplayed()
    }

    @Test
    fun `a post without reasons has no reason line`() {
        show(emptyList())
        compose.onNodeWithText("> ", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the line alone draws nothing for no reasons`() {
        compose.setContent {
            WiredTheme {
                ConnectedReasonLine(reasons = ConnectedReasons(emptyList()), modifier = Modifier.testTag("line"))
            }
        }
        compose.onNodeWithTag("line").assertDoesNotExist()
    }
}
