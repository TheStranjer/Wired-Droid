package zone.thewired.droid.feature.thread

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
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
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.ui.post.PostAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FocusDetailsTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val actions = mutableListOf<PostAction>()

    private fun show(post: Post) {
        compose.setContent { WiredTheme { FocusDetails(post = post, onAction = { actions += it }) } }
    }

    private fun counted(
        replies: Int = 0,
        boosts: Int = 0,
        favourites: Int = 1,
        quotes: Int? = null,
    ): Post =
        ThreadFixtures.post("3").copy(
            editedAt = null,
            visibility = Visibility.Public,
            repliesCount = replies,
            boostsCount = boosts,
            favouritesCount = favourites,
            quotesCount = quotes,
        )

    @Test
    fun `shows when a post was written and its counts as glyphs`() {
        show(counted())
        compose.onNodeWithTag(DATE_TAG).assertIsDisplayed()
        compose.onNodeWithTag(EDITED_TAG).assertDoesNotExist()
        compose.onNodeWithContentDescription("1 favourite").assertIsDisplayed().assertIsSelected()
        compose.onNodeWithContentDescription("0 boosts").assertIsDisplayed().assertIsNotSelected()
        compose.onNodeWithContentDescription("0 replies").assertIsDisplayed()
        compose.onAllNodesWithText("0", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithText("1", useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun `badges the replies glyph too`() {
        show(counted(replies = 4))
        compose.onNodeWithContentDescription("4 replies").assertIsDisplayed()
        compose.onAllNodesWithText("4", useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun `opens the engagement lists`() {
        show(counted(boosts = 2, quotes = 2))
        compose.onNodeWithContentDescription("1 favourite").performClick()
        compose.onNodeWithContentDescription("2 boosts").performClick()
        compose.onNodeWithContentDescription("2 quotes").performClick()
        assertEquals<List<PostAction>>(
            listOf(
                PostAction.OpenEngagement(kind = EngagementKind.Favourites),
                PostAction.OpenEngagement(kind = EngagementKind.Boosts),
                PostAction.OpenEngagement(kind = EngagementKind.Quotes),
            ),
            actions,
        )
    }

    @Test
    fun `shows quotes only when the server counts them`() {
        show(counted(quotes = null))
        compose.onNodeWithContentDescription("0 quotes").assertDoesNotExist()
        compose.onNodeWithContentDescription("1 quote").assertDoesNotExist()
    }

    @Test
    fun `says when an edited post was edited`() {
        show(counted().copy(editedAt = Instant.fromEpochSeconds(1_700_003_600L)))
        compose.onNodeWithTag(DATE_TAG).assertIsDisplayed()
        compose.onNodeWithTag(EDITED_TAG).assertIsDisplayed()
        compose.onNodeWithText("edited", substring = true).assertIsDisplayed()
    }

    @Test
    fun `names every visibility with a glyph and not in words`() {
        val words =
            mapOf(
                Visibility.Public to "public",
                Visibility.Unlisted to "unlisted",
                Visibility.FollowersOnly to "followers only",
                Visibility.Direct to "mentioned people only",
                Visibility.LocalOnly to "this server only",
            )
        compose.setContent {
            WiredTheme {
                Column {
                    for (visibility in Visibility.entries) {
                        FocusDetails(post = counted().copy(visibility = visibility), onAction = {})
                    }
                }
            }
        }
        for (visibility in Visibility.entries) {
            compose.onNodeWithContentDescription(words.getValue(visibility)).assertIsDisplayed()
            compose.onNodeWithText(words.getValue(visibility)).assertDoesNotExist()
        }
    }

    @Test
    fun `draws mixed counts`() {
        show(counted(replies = 0, boosts = 3, favourites = 12, quotes = 1500))
        compose.onNodeWithContentDescription("1500 quotes").assertIsDisplayed()
        compose.onNodeWithText("999+", useUnmergedTree = true).assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }
}
