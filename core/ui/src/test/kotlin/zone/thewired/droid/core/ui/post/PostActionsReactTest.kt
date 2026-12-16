package zone.thewired.droid.core.ui.post

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.ui.account.EmojiShelf
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.core.ui.account.LocalCustomEmojis
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1000dp")
class PostActionsReactTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val actions = mutableListOf<PostAction>()
    private val reactions = Capabilities(setOf(Capability.EmojiReactions))
    private val remoteCat =
        CustomEmoji(shortcode = "blobcat", url = "https://misskey.test/blobcat.png", domain = "misskey.test")

    /** Opens the picker and searches for the remote emoji, which otherwise sits below every standard one. */
    private fun searchRemote() {
        compose.onNodeWithContentDescription("react").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("blobcat")
        compose.waitForIdle()
    }

    private fun show(capabilities: Capabilities) {
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(
                    LocalAccountCapabilities provides capabilities,
                    LocalCustomEmojis provides
                        EmojiShelf(
                            custom = listOf(CustomEmoji(shortcode = "wiredcat", url = "https://x.test/wiredcat.png")),
                            remote = listOf(remoteCat),
                        ),
                ) {
                    PostActions(post = PostFixtures.post(), onAction = { actions += it })
                }
            }
        }
    }

    @Test
    fun `shows no react button without the capability`() {
        show(Capabilities.NONE)

        compose.onNodeWithContentDescription("react").assertDoesNotExist()
    }

    @Test
    fun `opens the picker when react is tapped`() {
        show(reactions)

        compose.onNodeWithContentDescription("react").performClick()

        compose.onNodeWithText("> pick an emoji").assertIsDisplayed()
    }

    @Test
    fun `sends the picked emoji as a reaction and closes the picker`() {
        show(Capabilities(setOf(Capability.EmojiReactions, Capability.CustomEmojiReactions)))
        compose.onNodeWithContentDescription("react").performClick()

        compose.onNodeWithContentDescription(":wiredcat:").performClick()

        val reaction = PostAction.ToggleReaction(emoji = "wiredcat", url = "https://x.test/wiredcat.png")
        assertEquals(listOf<PostAction>(reaction), actions)
        compose.onNodeWithText("> pick an emoji").assertDoesNotExist()
    }

    @Test
    fun `sends nothing when the picker is dismissed`() {
        show(reactions)
        compose.onNodeWithContentDescription("react").performClick()

        compose.onNodeWithContentDescription("Close sheet").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        compose.onNodeWithText("> pick an emoji").assertDoesNotExist()
        assertEquals(emptyList<PostAction>(), actions)
    }

    @Test
    fun `hides custom emoji when the server has no custom reactions`() {
        show(reactions)
        compose.onNodeWithContentDescription("react").performClick()

        compose.onNodeWithContentDescription(":wiredcat:").assertDoesNotExist()
    }

    @Test
    fun `offers custom emoji when the server has custom reactions`() {
        show(Capabilities(setOf(Capability.EmojiReactions, Capability.CustomEmojiReactions)))
        compose.onNodeWithContentDescription("react").performClick()

        compose.onNodeWithContentDescription(":wiredcat:").assertExists()
    }

    @Test
    fun `sends another instance's emoji as shortcode@domain`() {
        show(Capabilities(setOf(Capability.EmojiReactions, Capability.CustomEmojiReactions)))
        searchRemote()

        compose.onNodeWithText("from misskey.test").assertIsDisplayed()
        compose.onNodeWithContentDescription(":blobcat@misskey.test:").performClick()

        val reaction = PostAction.ToggleReaction(emoji = "blobcat@misskey.test", url = remoteCat.url)
        assertEquals(listOf<PostAction>(reaction), actions)
    }

    @Test
    fun `offers no remote emoji without custom reactions`() {
        show(reactions)
        searchRemote()

        compose.onNodeWithText("from misskey.test").assertDoesNotExist()
        compose.onNodeWithContentDescription(":blobcat@misskey.test:").assertDoesNotExist()
    }
}
