package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests what the emoji pack screen shows and asks for. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h2000dp")
class EmojiPackScreenTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The text fields of the screen. */
    private val fields = EmojiPackFixtures.fields()

    /** What the screen shows besides the emoji; changing it redraws. */
    private var state by mutableStateOf(EmojiPackFixtures.state)

    /** What the screen asked for, in order. */
    private val asked = mutableListOf<String>()

    /** Actions that record what they are asked. */
    private val actions =
        EmojiPackActions(
            onBack = { asked += "back" },
            onRetry = { asked += "retry" },
            onSetShared = { asked += "shared $it" },
            onSave = { asked += "save" },
            onAddEmoji = { asked += "add $it" },
            onRename = { emoji, shortcode -> asked += "rename ${emoji.shortcode} $shortcode" },
            onDeleteEmoji = { asked += "delete $it" },
            onDeletePack = { asked += "delete pack" },
            onDismissError = { asked += "dismiss" },
        )

    /** Shows the screen of the pack "blobs" holding [shown]. */
    private fun show(shown: List<AdminPackEmoji> = EmojiPackFixtures.emoji) {
        val data = EmojiPackFixtures.loaded(shown)
        compose.setContent {
            val emoji = data.collectAsLazyPagingItems()
            WiredTheme {
                EmojiPackScreen(
                    packName = "blobs",
                    state = state,
                    fields = fields,
                    emoji = emoji,
                    actions = actions,
                    account = "@lain@wired.example",
                )
            }
        }
    }

    @Test
    fun `shows the metadata and the emoji`() {
        show()
        compose.onNodeWithText("> about this pack").assertIsDisplayed()
        compose.onNodeWithText("description").assertTextContains("Blob emoji")
        compose.onNodeWithText(":blob:").assertIsDisplayed()
        compose.onNodeWithText("blob.png").assertIsDisplayed()
        compose.onNodeWithText(":blobcat:").assertIsDisplayed()
    }

    @Test
    fun `saving and sharing go to the view model`() {
        show()
        compose.onNodeWithText("let other servers download this pack").performClick()
        compose.onNodeWithText("[save]").performClick()
        assertEquals(listOf("shared false", "save"), asked)
    }

    @Test
    fun `back leaves`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(listOf("back"), asked)
    }

    @Test
    fun `the picker waits for a valid shortcode`() {
        show()
        compose.onNodeWithText("[pick an image]").assertIsNotEnabled()
        fields.newShortcode.setTextAndPlaceCursorAtEnd("new")
        compose.waitForIdle()
        compose.onNodeWithText("[pick an image]").assertIsEnabled()
    }

    @Test
    fun `renaming asks for the new shortcode`() {
        show()
        compose.onAllNodesWithText("[rename]").onFirst().performClick()
        compose.onNodeWithText("> rename :blob:").assertIsDisplayed()
        compose.onNodeWithText("new shortcode").assertTextContains("blob")
        compose.onNodeWithText("new shortcode").performTextReplacement("blob2")
        compose.onAllNodesWithText("[rename]").onLast().performClick()
        assertEquals(listOf("rename blob blob2"), asked)
        compose.onNodeWithText("> rename :blob:").assertDoesNotExist()
    }

    @Test
    fun `renaming can be dropped and waits for a valid shortcode`() {
        show()
        compose.onAllNodesWithText("[rename]").onFirst().performClick()
        compose.onNodeWithText("new shortcode").performTextReplacement("a b")
        compose.onAllNodesWithText("[rename]").onLast().assertIsNotEnabled()
        compose.onNodeWithText("[never mind]").performClick()
        compose.onNodeWithText("> rename :blob:").assertDoesNotExist()
        assertEquals(emptyList<String>(), asked)
    }

    @Test
    fun `deleting an emoji asks first`() {
        show()
        compose.onAllNodesWithText("[delete]").onFirst().performClick()
        compose.onNodeWithText("> delete :blob:?").assertIsDisplayed()
        compose.onNodeWithText("[never mind]").performClick()
        compose.onNodeWithText("> delete :blob:?").assertDoesNotExist()
        assertEquals(emptyList<String>(), asked)
        compose.onAllNodesWithText("[delete]").onFirst().performClick()
        compose.onAllNodesWithText("[delete]").onLast().performClick()
        assertEquals(listOf("delete blob"), asked)
        compose.onNodeWithText("> delete :blob:?").assertDoesNotExist()
    }

    @Test
    fun `deleting the pack asks first`() {
        show()
        compose.onNodeWithText("[delete pack]").performClick()
        compose.onNodeWithText("> delete the pack blobs?").assertIsDisplayed()
        compose.onNodeWithText("[never mind]").performClick()
        compose.onNodeWithText("> delete the pack blobs?").assertDoesNotExist()
        assertEquals(emptyList<String>(), asked)
        compose.onNodeWithText("[delete pack]").performClick()
        compose.onAllNodesWithText("[delete pack]").onLast().performClick()
        assertEquals(listOf("delete pack"), asked)
        compose.onNodeWithText("> delete the pack blobs?").assertDoesNotExist()
    }

    @Test
    fun `a problem shows the app's message`() {
        state = EmojiPackFixtures.state.copy(problem = EmojiPackProblem.UnreadableFile)
        show()
        compose.onNodeWithText("that file could not be read.").assertIsDisplayed()
        state = EmojiPackFixtures.state.copy(problem = EmojiPackProblem.BadShortcode)
        compose.waitForIdle()
        compose.onNodeWithText("a shortcode is letters, digits, _ and - only.").assertIsDisplayed()
        compose.onNodeWithContentDescription("dismiss").performClick()
        assertEquals(listOf("dismiss"), asked)
    }

    @Test
    @Config(qualifiers = "w360dp-h500dp")
    fun `a problem that arrives while scrolled down is brought into view`() {
        show()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("[delete pack]"))
        state = EmojiPackFixtures.state.copy(problem = EmojiPackProblem.UnreadableFile)
        compose.waitForIdle()
        compose.onNodeWithText("that file could not be read.").assertIsDisplayed()
    }

    @Test
    fun `a failed load offers a retry`() {
        state = EmojiPackUiState(isLoading = false, error = SessionError.Forbidden)
        show()
        compose.onNodeWithText("not allowed").assertIsDisplayed()
        compose.onNodeWithText("[save]").assertIsNotEnabled()
        compose.onNodeWithText("[retry]").performClick()
        assertEquals(listOf("retry"), asked)
    }

    @Test
    fun `an empty pack says so`() {
        show(shown = emptyList())
        compose.onNodeWithText("this pack has no emoji yet.").assertIsDisplayed()
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
    }
}
