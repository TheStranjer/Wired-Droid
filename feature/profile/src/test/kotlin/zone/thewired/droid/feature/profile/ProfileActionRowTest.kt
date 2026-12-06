package zone.thewired.droid.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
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
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.Test
import kotlin.test.assertEquals

/** The row of action glyphs under the relationship line of the profile, and the mute toggle in it. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ProfileActionRowTest {
    @get:Rule
    val compose = WiredComposeRule()

    private var mutes = 0
    private var edits = 0
    private val messaged = mutableListOf<String>()
    private val mentioned = mutableListOf<String>()
    private val links = mutableListOf<RichLink>()

    private val actions =
        ProfileActions(
            onToggleFollow = {},
            onToggleMute = { mutes++ },
            onToggleBlock = {},
            onEditProfile = { edits++ },
            onMessage = { messaged += it },
            onMention = { mentioned += it },
            onOpenListens = {},
            onOpenFollowList = {},
            onAction = { _, _ -> },
            onRetry = {},
            onRefresh = {},
            onSelectFilter = {},
            onLinkClick = { links += it },
        )

    private fun show(
        relationship: Relationship? = ProfileFixtures.relationship(),
        isBusy: Boolean = false,
        url: String? = URL,
    ) {
        val state =
            ProfileHeaderState.Loaded(
                profile = ProfileFixtures.profile().copy(url = url),
                relationship = relationship,
                isSelf = relationship == null,
                isFollowBusy = isBusy,
            )
        compose.setContent {
            WiredTheme {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    ProfileHeader(state = state, actions = actions)
                }
            }
        }
    }

    private fun glyph(description: String) = compose.onNodeWithContentDescription(description)

    @Test
    fun `another account shows message, mention, mute and open in browser and no menu`() {
        show()
        glyph("message").assertIsDisplayed()
        glyph("mention").assertIsDisplayed()
        glyph("mute").assertIsDisplayed()
        glyph("open in browser").assertIsDisplayed()
        glyph("more").assertDoesNotExist()
        glyph("edit profile").assertDoesNotExist()
    }

    @Test
    fun `the own profile shows edit profile and open in browser only`() {
        show(relationship = null)
        glyph("edit profile").assertIsDisplayed()
        glyph("open in browser").assertIsDisplayed()
        glyph("message").assertDoesNotExist()
        glyph("mention").assertDoesNotExist()
        glyph("mute").assertDoesNotExist()
        glyph("more").assertDoesNotExist()
    }

    @Test
    fun `an account without a web address has no open in browser`() {
        show(url = null)
        glyph("open in browser").assertDoesNotExist()
        glyph("message").assertIsDisplayed()
    }

    @Test
    fun `the own profile without a web address has no open in browser`() {
        show(relationship = null, url = null)
        glyph("open in browser").assertDoesNotExist()
        glyph("edit profile").assertIsDisplayed()
    }

    @Test
    fun `message writes to the account`() {
        show()
        glyph("message").performClick()
        assertEquals(listOf("@lain@example.com"), messaged)
        assertEquals(emptyList(), mentioned)
    }

    @Test
    fun `mention starts a post with the handle`() {
        show()
        glyph("mention").performClick()
        assertEquals(listOf("@lain@example.com"), mentioned)
        assertEquals(emptyList(), messaged)
    }

    @Test
    fun `open in browser follows the web address`() {
        show()
        glyph("open in browser").performClick()
        assertEquals<List<RichLink>>(listOf(RichLink.Url(URL)), links)
    }

    @Test
    fun `edit profile opens the editor`() {
        show(relationship = null)
        glyph("edit profile").performClick()
        assertEquals(1, edits)
    }

    @Test
    fun `an account that is not muted offers to mute and is not selected`() {
        show()
        glyph("mute").assertIsNotSelected().assertIsEnabled()
        glyph("unmute").assertDoesNotExist()
    }

    @Test
    fun `mute takes one tap and asks nothing`() {
        show()
        glyph("mute").performClick()
        compose.onNode(isDialog()).assertDoesNotExist()
        assertEquals(1, mutes)
    }

    @Test
    fun `a muted account offers to unmute and is selected`() {
        show(relationship = ProfileFixtures.relationship().copy(isMuting = true))
        glyph("unmute").assertIsSelected()
        glyph("mute").assertDoesNotExist()
    }

    @Test
    fun `unmute takes one tap`() {
        show(relationship = ProfileFixtures.relationship().copy(isMuting = true))
        glyph("unmute").performClick()
        assertEquals(1, mutes)
    }

    @Test
    fun `mute is off while a change is busy`() {
        show(isBusy = true)
        glyph("mute").assertIsNotEnabled().performClick()
        assertEquals(0, mutes)
    }

    @Test
    fun `draws another account that is not muted`() {
        show()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws another account that is muted`() {
        show(relationship = ProfileFixtures.relationship().copy(isMuting = true))
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws the own profile`() {
        show(relationship = null)
        compose.onRoot().captureRoboImage()
    }

    private companion object {
        /** The web address of the profile in the tests. */
        const val URL = "https://x.example/@lain"
    }
}
