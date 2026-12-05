package zone.thewired.droid.feature.profile

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileCountsTest {
    @get:Rule
    val compose = WiredComposeRule()

    private fun show(count: Int) {
        val profile =
            ProfileFixtures.profile().copy(postsCount = count, followingCount = count, followersCount = count)
        val state =
            ProfileHeaderState.Loaded(
                profile = profile,
                relationship = null,
                isSelf = true,
                isFollowBusy = false,
            )
        val actions =
            ProfileActions(
                onToggleFollow = {},
                onToggleMute = {},
                onToggleBlock = {},
                onEditProfile = {},
                onMessage = {},
                onMention = {},
                onOpenListens = {},
                onOpenFollowList = {},
                onAction = { _, _ -> },
                onRetry = {},
                onRefresh = {},
                onSelectFilter = {},
                onLinkClick = {},
            )
        compose.setContent { WiredTheme(ThemeName.Wired) { ProfileHeader(state = state, actions = actions) } }
    }

    @Test
    fun `words a count of one in the singular`() {
        show(count = 1)
        compose.onNodeWithText("1 post").assertIsDisplayed()
        compose.onNodeWithText("1 following").assertIsDisplayed()
        compose.onNodeWithText("1 follower").assertIsDisplayed()
    }

    @Test
    fun `words a count of two in the plural`() {
        show(count = 2)
        compose.onNodeWithText("2 posts").assertIsDisplayed()
        compose.onNodeWithText("2 following").assertIsDisplayed()
        compose.onNodeWithText("2 followers").assertIsDisplayed()
    }

    @Test
    fun `does not read the separators between the counts`() {
        show(count = 2)
        compose.onAllNodesWithText("·").assertCountEquals(0)
    }
}
