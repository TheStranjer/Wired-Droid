package zone.thewired.droid.feature.profile

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Profile
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileCountsTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val opened = mutableListOf<FollowListKind>()

    private fun show(count: Int) {
        show(ProfileFixtures.profile().copy(postsCount = count, followingCount = count, followersCount = count))
    }

    private fun show(profile: Profile) {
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
                onOpenFollowList = { opened += it },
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

    @Test
    fun `says when both counts and both lists are hidden`() {
        show(
            ProfileFixtures.profile().copy(
                followersCount = 0,
                followingCount = 0,
                isFollowersCountHidden = true,
                isFollowingCountHidden = true,
                areFollowersHidden = true,
                areFollowsHidden = true,
            ),
        )
        val noClick = SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick)
        compose.onNodeWithText("following hidden").assertIsDisplayed().assert(noClick)
        compose.onNodeWithText("followers hidden").assertIsDisplayed().assert(noClick)
        compose.onAllNodesWithText("0 following").assertCountEquals(0)
    }

    @Test
    fun `opens the followers list when only the count is hidden`() {
        show(ProfileFixtures.profile().copy(isFollowersCountHidden = true, isFollowingCountHidden = true))
        compose.onNodeWithText("following hidden").assertHasClickAction().performClick()
        compose.onNodeWithText("followers hidden").assertHasClickAction().performClick()
        assertEquals(listOf(FollowListKind.Following, FollowListKind.Followers), opened)
    }

    @Test
    fun `shows a count whose list is hidden as plain text`() {
        show(ProfileFixtures.profile().copy(followersCount = 12, areFollowersHidden = true, areFollowsHidden = true))
        val noClick = SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick)
        compose.onNodeWithText("12 followers").assertIsDisplayed().assert(noClick)
        compose.onNodeWithText("20 following").assertIsDisplayed().assert(noClick)
    }
}
