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

/** The `more` menu of another account's profile. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ProfileMenuTest {
    @get:Rule
    val compose = WiredComposeRule()

    private var mutes = 0

    private val actions =
        ProfileActions(
            onToggleFollow = {},
            onToggleMute = { mutes++ },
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

    @Test
    fun `the menu offers mute only`() {
        show()
        more().performClick()
        compose.onNodeWithText("mute").assertIsDisplayed()
        compose.onNodeWithText("block").assertDoesNotExist()
    }

    @Test
    fun `the menu names the current state`() {
        show(relationship = moderated)
        more().performClick()
        compose.onNodeWithText("unmute").assertIsDisplayed()
        compose.onNodeWithText("unblock").assertDoesNotExist()
    }

    @Test
    fun `a muted account shows the dim word`() {
        show(relationship = moderated)
        compose.onNodeWithText("muted").assertIsDisplayed()
    }

    @Test
    fun `an account that is not muted shows no word`() {
        show()
        compose.onNodeWithText("muted").assertDoesNotExist()
    }

    @Test
    fun `mute takes one tap`() {
        show()
        choose("mute")
        compose.onNode(isDialog()).assertDoesNotExist()
        assertEquals(1, mutes)
    }

    @Test
    fun `the menu is off while a change is busy`() {
        show(isBusy = true)
        more().assertIsNotEnabled()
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

    @Test
    fun `draws the open menu in the wired theme`() = captureMenu(ThemeName.Wired)

    @Test
    fun `draws the open menu in the lain theme`() = captureMenu(ThemeName.Lain)

    @Test
    fun `draws the open menu in the bnet theme`() = captureMenu(ThemeName.Bnet)
}
