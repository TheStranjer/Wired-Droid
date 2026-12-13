package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.core.ui.account.LocalActiveAccountId
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests the moderator's entries in a post's overflow menu. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class PostModerationMenuTest {
    /** Hosts the card. */
    @get:Rule
    val compose = WiredComposeRule()

    /** A public post by another account, not yet marked sensitive. */
    private val post = SampleData.post("1").copy(isSensitive = false)

    /** What the card asked for. */
    private val recorded = mutableListOf<PostAction>()

    /** What the delete entry asks before it acts. */
    private val question = "> delete this post as a moderator?"

    /** Shows the post to a reader with [capabilities], in the Wired theme. */
    private fun show(capabilities: Capabilities = Capabilities(setOf(Capability.AdminPosts))) {
        compose.setContent {
            CompositionLocalProvider(
                LocalAccountCapabilities provides capabilities,
                LocalActiveAccountId provides "someone-else",
            ) {
                WiredTheme(ThemeName.Wired) {
                    Box(Modifier.background(WiredTheme.colors.background)) {
                        PostCard(post = post, now = PostFixtures.now, onAction = { recorded += it })
                    }
                }
            }
        }
    }

    /** Opens the card's menu. */
    private fun openMenu() {
        compose.onNodeWithContentDescription("more").performClick()
    }

    /** Opens the card's menu and taps [entry]. */
    private fun choose(entry: String) {
        openMenu()
        compose.onNodeWithText(entry).performClick()
        compose.waitForIdle()
    }

    @Test
    fun `a moderator marks a post sensitive in one tap`() {
        show()

        choose("mark sensitive (moderator)")

        assertEquals(listOf<PostAction>(PostModeration.SetSensitive(isSensitive = true)), recorded)
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `a moderator narrows a post in one tap`() {
        show()

        choose("make unlisted (moderator)")

        assertEquals(listOf<PostAction>(PostModeration.SetVisibility(visibility = Visibility.Unlisted)), recorded)
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `deleting as a moderator asks first`() {
        show()

        choose("delete (moderator)")
        compose.onNodeWithText(question).assertIsDisplayed()
        compose.onNodeWithText("[never mind]").performClick()

        compose.onNodeWithText(question).assertDoesNotExist()
        assertEquals(emptyList<PostAction>(), recorded)

        choose("delete (moderator)")
        compose.onNodeWithText("[delete]").performClick()

        compose.onNodeWithText(question).assertDoesNotExist()
        assertEquals(listOf<PostAction>(PostModeration.Delete), recorded)
    }

    @Test
    fun `no moderation entries for an ordinary account`() {
        show(Capabilities.NONE)

        openMenu()

        compose.onNodeWithText("report").assertIsDisplayed()
        compose.onNodeWithText("mark sensitive (moderator)").assertDoesNotExist()
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `the moderator's menu`() {
        show()

        openMenu()

        compose.onNodeWithText("delete (moderator)").assertIsDisplayed()
        captureScreenRoboImage("build/outputs/roborazzi/PostModerationMenu.png")
    }
}
