package zone.thewired.droid.feature.profile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithContentDescription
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

/** The menu and the badges of another account's profile. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ProfileMenuTest {
    @get:Rule
    val compose = WiredComposeRule()

    private var mutes = 0
    private var blocks = 0

    private val actions =
        ProfileActions(
            onToggleFollow = {},
            onToggleMute = { mutes++ },
            onToggleBlock = { blocks++ },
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

    private val moderated = ProfileFixtures.relationship().copy(isMuting = true, isBlocking = true)

    private fun show(
        relationship: Relationship? = ProfileFixtures.relationship(),
        isBusy: Boolean = false,
        theme: ThemeName = ThemeName.Wired,
    ) {
        val state =
            ProfileHeaderState.Loaded(
                profile = ProfileFixtures.profile(),
                relationship = relationship,
                isSelf = relationship == null,
                isFollowBusy = isBusy,
            )
        compose.setContent { WiredTheme(theme) { ProfileHeader(state = state, actions = actions) } }
    }

    private fun more() = compose.onNodeWithContentDescription("more")

    private fun choose(entry: String) {
        more().performClick()
        compose.onNodeWithText(entry).performClick()
    }

    private fun question() = compose.onNodeWithText("> block @lain@example.com?")

    @Test
    fun `the menu offers mute and block`() {
        show()
        more().performClick()
        compose.onNodeWithText("mute").assertIsDisplayed()
        compose.onNodeWithText("block").assertIsDisplayed()
    }

    @Test
    fun `the menu names the current state`() {
        show(relationship = moderated)
        more().performClick()
        compose.onNodeWithText("unmute").assertIsDisplayed()
        compose.onNodeWithText("unblock").assertIsDisplayed()
    }

    @Test
    fun `mute takes one tap`() {
        show()
        choose("mute")
        compose.onNode(isDialog()).assertDoesNotExist()
        compose.onNodeWithText("block").assertDoesNotExist()
        assertEquals(1, mutes)
        assertEquals(0, blocks)
    }

    @Test
    fun `block asks first`() {
        show()
        choose("block")
        question().assertIsDisplayed()
        compose.onNodeWithText("they can’t follow you or see your posts, and you won’t see theirs.").assertIsDisplayed()
        assertEquals(0, blocks)
        compose.onNodeWithText("[block]").performClick()
        question().assertDoesNotExist()
        assertEquals(1, blocks)
    }

    @Test
    fun `cancelling does not block`() {
        show()
        choose("block")
        compose.onNodeWithText("[cancel block]").performClick()
        question().assertDoesNotExist()
        assertEquals(0, blocks)
    }

    @Test
    fun `unblock takes one tap`() {
        show(relationship = moderated)
        choose("unblock")
        compose.onNode(isDialog()).assertDoesNotExist()
        assertEquals(1, blocks)
        assertEquals(0, mutes)
    }

    @Test
    fun `the menu is off while a change is busy`() {
        show(isBusy = true)
        more().assertIsNotEnabled()
    }

    @Test
    fun `badges show muting and blocking`() {
        show(relationship = moderated)
        compose.onNodeWithText("muted").assertIsDisplayed()
        compose.onNodeWithText("blocked").assertIsDisplayed()
    }

    @Test
    fun `there are no badges without muting or blocking`() {
        show()
        compose.onNodeWithText("muted").assertDoesNotExist()
        compose.onNodeWithText("blocked").assertDoesNotExist()
    }

    @Test
    fun `the own profile has no menu`() {
        show(relationship = null)
        more().assertDoesNotExist()
    }

    private fun captureMenu(theme: ThemeName) {
        show(theme = theme)
        more().performClick()
        compose.onNode(isPopup()).captureRoboImage()
    }

    private fun captureQuestion(theme: ThemeName) {
        show(theme = theme)
        choose("block")
        compose.onNode(isDialog()).captureRoboImage()
    }

    @Test
    fun `draws the open menu in the wired theme`() = captureMenu(ThemeName.Wired)

    @Test
    fun `draws the open menu in the lain theme`() = captureMenu(ThemeName.Lain)

    @Test
    fun `draws the open menu in the bnet theme`() = captureMenu(ThemeName.Bnet)

    @Test
    fun `draws the block question in the wired theme`() = captureQuestion(ThemeName.Wired)

    @Test
    fun `draws the block question in the lain theme`() = captureQuestion(ThemeName.Lain)

    @Test
    fun `draws the block question in the bnet theme`() = captureQuestion(ThemeName.Bnet)
}
