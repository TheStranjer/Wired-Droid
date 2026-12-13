package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.AdminSamples
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests what the get-packs screen shows and asks for. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h2000dp")
class EmojiRemoteScreenTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The field for the server to browse. */
    private val serverField = TextFieldState()

    /** The field for the name of a zipped pack. */
    private val archiveName = TextFieldState()

    /** What the screen shows besides the packs. */
    private var state by mutableStateOf(EmojiRemoteUiState())

    /** The state after a browse. */
    private val browsed = EmojiRemoteUiState(server = "other.example")

    /** The pack the other server lets this one download. */
    private val blobs = AdminSamples.emojiPack("blobs")

    /** A pack the other server keeps to itself. */
    private val cats = AdminSamples.emojiPack("cats", 1).copy(metadata = AdminEmojiPackMetadata())

    /** The downloads that were asked for, each with the name asked. */
    private val downloaded = mutableListOf<Pair<AdminEmojiPack, String>>()

    /** What else the screen asked for, in order. */
    private val asked = mutableListOf<String>()

    /** Actions that record what they are asked. */
    private val actions =
        EmojiRemoteActions(
            onBack = { asked += "back" },
            onBrowse = { asked += "browse" },
            onDownload = { pack, saveAs -> downloaded += pack to saveAs },
            onImport = { asked += "import" },
            onUploadArchive = { asked += "upload $it" },
            onDismiss = { asked += "dismiss" },
        )

    /** Shows the screen over the other server's packs, [shown], as [given] holds it. */
    private fun show(
        given: EmojiRemoteUiState = EmojiRemoteUiState(),
        shown: List<AdminEmojiPack> = listOf(blobs, cats),
    ) {
        state = given
        val data = EmojiPacksFixtures.loaded(shown)
        compose.setContent {
            val packs = data.collectAsLazyPagingItems()
            WiredTheme {
                EmojiRemoteScreen(
                    state = state,
                    serverField = serverField,
                    archiveName = archiveName,
                    packs = packs,
                    actions = actions,
                    account = "@lain@wired.example",
                )
            }
        }
    }

    /** Opens the download question of the pack that can be downloaded. */
    private fun askDownload() {
        compose.onNodeWithText("[download]").performClick()
    }

    /** Confirms the download question. */
    private fun confirmDownload() {
        compose.onAllNodesWithText("[download]").onLast().performClick()
    }

    @Test
    fun `before a browse the screen explains itself`() {
        show()
        compose.onNodeWithText("> get packs").assertIsDisplayed()
        compose.onNodeWithText("type a server and browse its shared packs.").assertIsDisplayed()
        compose.onNodeWithText("blobs").assertDoesNotExist()
    }

    @Test
    fun `back leaves`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(listOf("back"), asked)
    }

    @Test
    fun `browse lists the typed server`() {
        show()
        compose.onNodeWithText("[browse]").performClick()
        assertEquals(listOf("browse"), asked)
        state = browsed
        compose.onNodeWithText("blobs").assertIsDisplayed()
        compose.onNodeWithText("cats").assertIsDisplayed()
        compose.onAllNodesWithText("[download]").assertCountEquals(1)
        compose.onAllNodesWithText("[not shared]").assertCountEquals(1)
        compose.onNodeWithText("type a server and browse its shared packs.").assertDoesNotExist()
    }

    @Test
    fun `the keyboard's search key browses`() {
        show()
        compose.onNodeWithText("server, like emoji.example").performImeAction()
        assertEquals(listOf("browse"), asked)
    }

    @Test
    fun `a server without packs says so`() {
        show(given = browsed, shown = emptyList())
        compose.onNodeWithText("that server shares no packs.").assertIsDisplayed()
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
    }

    @Test
    fun `downloading asks for the name and keeps the pack's by default`() {
        show(given = browsed)
        askDownload()
        compose.onNodeWithText("> download blobs").assertIsDisplayed()
        compose.onNodeWithText("save as").assertTextContains("blobs")
        confirmDownload()
        assertEquals(listOf(blobs to "blobs"), downloaded)
        compose.onNodeWithText("> download blobs").assertDoesNotExist()
    }

    @Test
    fun `a pack can be downloaded under another name`() {
        show(given = browsed)
        askDownload()
        compose.onNodeWithText("save as").performTextReplacement("theirs")
        confirmDownload()
        assertEquals(listOf(blobs to "theirs"), downloaded)
    }

    @Test
    fun `tapping a shared pack asks too, and the question can be dropped`() {
        show(given = browsed)
        compose.onNodeWithText("blobs").performClick()
        compose.onNodeWithText("> download blobs").assertIsDisplayed()
        compose.onNodeWithText("[never mind]").performClick()
        compose.onNodeWithText("> download blobs").assertDoesNotExist()
        assertEquals(emptyList<Pair<AdminEmojiPack, String>>(), downloaded)
    }

    @Test
    fun `a pack that is not shared cannot be downloaded`() {
        show(given = browsed)
        compose.onNodeWithText("cats").performClick()
        compose.onNodeWithText("> download cats").assertDoesNotExist()
        compose.onNodeWithText("save as").assertDoesNotExist()
    }

    @Test
    fun `import asks the server`() {
        show()
        compose.onNodeWithText("[import from disk]").performClick()
        assertEquals(listOf("import"), asked)
    }

    @Test
    fun `the notices say what happened and go away when tapped`() {
        show(given = EmojiRemoteUiState(added = "blobs"))
        compose.onNodeWithText("blobs is on this server now.").performClick()
        state = EmojiRemoteUiState(imported = listOf("a", "b"))
        compose.onNodeWithText("imported: a, b").performClick()
        state = EmojiRemoteUiState(imported = emptyList())
        compose.onNodeWithText("nothing new on disk.").performClick()
        assertEquals(listOf("dismiss", "dismiss", "dismiss"), asked)
    }

    @Test
    @Config(qualifiers = "w360dp-h320dp")
    fun `a new notice is brought into view`() {
        show(given = browsed)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("cats"))
        state = browsed.copy(added = "blobs")
        compose.onNodeWithText("blobs is on this server now.").assertIsDisplayed()
    }

    @Test
    fun `a problem or an error shows`() {
        show(given = EmojiRemoteUiState(problem = EmojiPackProblem.UnreadableFile))
        compose.onNodeWithText("that file could not be read.").assertIsDisplayed()
        compose.onNodeWithContentDescription("dismiss").performClick()
        state = EmojiRemoteUiState(error = SessionError.Server(500, "Could not fetch the pack list"))
        compose.onNodeWithText("Could not fetch the pack list").assertIsDisplayed()
        state = EmojiRemoteUiState(error = SessionError.Forbidden)
        compose.onNodeWithText("not allowed").assertIsDisplayed()
        assertEquals(listOf("dismiss"), asked)
    }

    @Test
    fun `the zip button waits for a name`() {
        show()
        compose.onNodeWithText("[pick a zip]").assertIsNotEnabled()
        compose.onNodeWithText("pack name").performTextInput("zipped")
        compose.onNodeWithText("[pick a zip]").assertIsEnabled()
    }

    @Test
    fun `buttons wait while busy`() {
        archiveName.setTextAndPlaceCursorAtEnd("zipped")
        show(given = browsed.copy(isBusy = true))
        compose.onNodeWithText("[import from disk]").assertIsNotEnabled()
        compose.onNodeWithText("[pick a zip]").assertIsNotEnabled()
        compose.onNodeWithText("[download]").assertIsNotEnabled()
        compose.onNodeWithText("blobs").performClick()
        compose.onAllNodesWithText("[download]").onLast().assertIsNotEnabled()
    }
}
