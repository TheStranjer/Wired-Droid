package zone.thewired.droid.feature.profile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Relationship
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the follow button of another account's profile asks before it unfollows. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class UnfollowDialogTest {
    @get:Rule
    val compose = WiredComposeRule()

    private var follows = 0

    private val actions =
        ProfileActions(
            onToggleFollow = { follows++ },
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

    private fun show(
        relationship: Relationship = ProfileFixtures.relationship(isFollowing = true),
        theme: ThemeName = ThemeName.Wired,
    ) {
        val state =
            ProfileHeaderState.Loaded(
                profile = ProfileFixtures.profile(),
                relationship = relationship,
                isSelf = false,
                isFollowBusy = false,
            )
        compose.setContent { WiredTheme(theme) { ProfileHeader(state = state, actions = actions) } }
    }

    private fun title() = compose.onNodeWithText("> unfollow @lain@example.com?")

    private fun capture(theme: ThemeName) {
        show(theme = theme)
        compose.onNodeWithText("[unfollow]").performClick()
        compose.onNode(isDialog()).captureRoboImage()
    }

    @Test
    fun `unfollow asks first`() {
        show()
        compose.onNodeWithText("[unfollow]").performClick()
        title().assertIsDisplayed()
        compose.onNodeWithText("their posts stop showing on your home timeline.").assertIsDisplayed()
        assertEquals(0, follows)
    }

    @Test
    fun `confirming unfollows`() {
        show()
        compose.onNodeWithText("[unfollow]").performClick()
        compose.onNode(hasText("[unfollow]") and hasAnyAncestor(isDialog())).performClick()
        title().assertDoesNotExist()
        assertEquals(1, follows)
    }

    @Test
    fun `cancelling keeps following`() {
        show()
        compose.onNodeWithText("[unfollow]").performClick()
        compose.onNodeWithText("[cancel unfollow]").performClick()
        title().assertDoesNotExist()
        assertEquals(0, follows)
    }

    @Test
    fun `following needs no confirmation`() {
        show(relationship = ProfileFixtures.relationship())
        compose.onNodeWithText("[follow]").performClick()
        compose.onNode(isDialog()).assertDoesNotExist()
        assertEquals(1, follows)
    }

    @Test
    fun `a waiting request is taken back at once`() {
        show(relationship = ProfileFixtures.relationship(isRequested = true))
        compose.onNodeWithText("[requested]").performClick()
        compose.onNode(isDialog()).assertDoesNotExist()
        assertEquals(1, follows)
    }

    @Test
    fun `draws the unfollow question in the wired theme`() = capture(ThemeName.Wired)

    @Test
    fun `draws the unfollow question in the lain theme`() = capture(ThemeName.Lain)

    @Test
    fun `draws the unfollow question in the bnet theme`() = capture(ThemeName.Bnet)
}
