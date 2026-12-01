package zone.thewired.droid.feature.thread

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import kotlin.test.Test
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FocusDetailsTest {
    @get:Rule
    val compose = WiredComposeRule()

    private fun show(post: Post) {
        compose.setContent { WiredTheme { FocusDetails(post = post) } }
    }

    private fun counted(
        replies: Int = 3,
        boosts: Int = 1,
        favourites: Int = 0,
    ): Post =
        ThreadFixtures.post("3").copy(
            editedAt = null,
            visibility = Visibility.Public,
            repliesCount = replies,
            boostsCount = boosts,
            favouritesCount = favourites,
        )

    @Test
    fun `shows when a public post was written and its counts in words`() {
        show(counted())
        compose.onNodeWithTag(DATE_TAG).assertIsDisplayed()
        compose.onNodeWithTag(EDITED_TAG).assertDoesNotExist()
        compose.onNodeWithText("public").assertIsDisplayed()
        compose.onNodeWithText("3 replies").assertIsDisplayed()
        compose.onNodeWithText("1 boost").assertIsDisplayed()
        compose.onNodeWithText("0 favourites").assertIsDisplayed()
    }

    @Test
    fun `uses the singular for a count of one`() {
        show(counted(replies = 1, boosts = 2, favourites = 1))
        compose.onNodeWithText("1 reply").assertIsDisplayed()
        compose.onNodeWithText("2 boosts").assertIsDisplayed()
        compose.onNodeWithText("1 favourite").assertIsDisplayed()
    }

    @Test
    fun `says when an edited post was edited`() {
        show(counted().copy(editedAt = Instant.fromEpochSeconds(1_700_003_600L)))
        compose.onNodeWithTag(DATE_TAG).assertIsDisplayed()
        compose.onNodeWithTag(EDITED_TAG).assertIsDisplayed()
        compose.onNodeWithText("edited", substring = true).assertIsDisplayed()
    }

    @Test
    fun `names every visibility`() {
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
                        FocusDetails(post = counted().copy(visibility = visibility))
                    }
                }
            }
        }
        for (visibility in Visibility.entries) {
            compose.onNodeWithText(words.getValue(visibility)).assertIsDisplayed()
        }
    }
}
