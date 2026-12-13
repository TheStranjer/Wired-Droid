package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests what the emoji packs list shows and asks for. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EmojiPacksScreenTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The name field of the new pack dialog. */
    private val newPackName = TextFieldState()

    /** The packs that were asked to open. */
    private val opened = mutableListOf<String>()

    /** What else the screen asked for, in order. */
    private val asked = mutableListOf<String>()

    /** Actions that record what they are asked. */
    private val actions =
        EmojiPacksActions(
            onBack = { asked += "back" },
            onOpenPack = { opened += it },
            onCreatePack = { asked += "create" },
            onReload = { asked += "reload" },
            onDismissNotice = { asked += "dismiss notice" },
            onDismissError = { asked += "dismiss error" },
        )

    /** Shows the list of [shown] as [state] holds it, with [given] as its actions. */
    private fun show(
        shown: List<AdminEmojiPack> = EmojiPacksFixtures.packs,
        state: EmojiPacksUiState = EmojiPacksUiState(),
        given: EmojiPacksActions = actions,
    ) {
        val data = EmojiPacksFixtures.loaded(shown)
        compose.setContent {
            val packs = data.collectAsLazyPagingItems()
            WiredTheme {
                EmojiPacksScreen(
                    account = "@lain@wired.example",
                    state = state,
                    newPackName = newPackName,
                    packs = packs,
                    actions = given,
                )
            }
        }
    }

    @Test
    fun `lists packs with their count and description`() {
        show()
        compose.onNodeWithText("> emoji packs").assertIsDisplayed()
        compose.onNodeWithText("blobs").assertIsDisplayed()
        compose.onAllNodesWithText("[shared]").assertCountEquals(1)
        compose.onNodeWithText("2 emoji").assertIsDisplayed()
        compose.onNodeWithText("Blob emoji").assertIsDisplayed()
        compose.onNodeWithText("cats").assertIsDisplayed()
        compose.onNodeWithText("1 emoji").assertIsDisplayed()
    }

    @Test
    fun `tapping a pack opens it`() {
        show()
        compose.onNodeWithText("blobs").performClick()
        assertEquals(listOf("blobs"), opened)
    }

    @Test
    fun `back leaves`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(listOf("back"), asked)
    }

    @Test
    fun `the new pack dialog creates a pack`() {
        show()
        compose.onNodeWithText("[new pack]").performClick()
        compose.onNodeWithText("> new emoji pack").assertIsDisplayed()
        compose.onNodeWithText("[create]").assertIsNotEnabled()
        compose.onNodeWithText("pack name").performTextInput("new")
        compose.onNodeWithText("[create]").performClick()
        assertEquals(listOf("create"), asked)
        compose.onNodeWithText("> new emoji pack").assertDoesNotExist()
    }

    @Test
    fun `the new pack dialog can be dropped`() {
        show()
        compose.onNodeWithText("[new pack]").performClick()
        compose.onNodeWithText("[never mind]").performClick()
        compose.onNodeWithText("> new emoji pack").assertDoesNotExist()
        assertEquals(emptyList<String>(), asked)
    }

    @Test
    fun `reload asks the server`() {
        show()
        compose.onNodeWithText("[reload from disk]").performClick()
        assertEquals(listOf("reload"), asked)
    }

    @Test
    fun `the reload notice shows and goes away when tapped`() {
        show(state = EmojiPacksUiState(isReloaded = true))
        compose.onNodeWithText("the server read its emoji again.").performClick()
        assertEquals(listOf("dismiss notice"), asked)
    }

    @Test
    fun `get packs shows only when it leads somewhere`() {
        show()
        compose.onNodeWithText("[get packs]").assertDoesNotExist()
    }

    @Test
    fun `get packs leads there`() {
        show(given = actions.copy(onOpenRemote = { asked += "get packs" }))
        compose.onNodeWithText("[get packs]").performClick()
        assertEquals(listOf("get packs"), asked)
    }

    @Test
    fun `buttons wait while busy`() {
        show(state = EmojiPacksUiState(isBusy = true))
        compose.onNodeWithText("[new pack]").assertIsNotEnabled()
        compose.onNodeWithText("[reload from disk]").assertIsNotEnabled()
    }

    @Test
    fun `an error shows with its reason`() {
        show(state = EmojiPacksUiState(error = SessionError.Server(400, "nope")))
        compose.onNodeWithText("nope").assertIsDisplayed()
        compose.onNodeWithContentDescription("dismiss").performClick()
        assertEquals(listOf("dismiss error"), asked)
    }

    @Test
    fun `an error without the server's words shows its name`() {
        show(state = EmojiPacksUiState(error = SessionError.Forbidden))
        compose.onNodeWithText("not allowed").assertIsDisplayed()
    }

    @Test
    fun `an empty list says so`() {
        show(shown = emptyList())
        compose.onNodeWithText("no emoji packs yet. make one, or get some from another server.").assertIsDisplayed()
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
    }
}
