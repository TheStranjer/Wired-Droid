package zone.thewired.droid.feature.dms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.model.ConversationSummary
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MessagesScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val progressBar = SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
    private val selected = mutableListOf<MessagesSection>()
    private val threads = mutableListOf<String>()
    private val chatsOpened = mutableListOf<String>()
    private var newMessages = 0

    private val actions =
        MessagesActions(
            onSelectSection = { selected += it },
            onOpenThread = { threads += it },
            onOpenChat = { chatsOpened += it },
            onNewMessage = { newMessages++ },
        )

    private val conversations =
        listOf(
            DmsFixtures.conversation(
                id = "d1",
                participants = listOf(DmsFixtures.author("2", "Lain"), DmsFixtures.author("3", "Eiri")),
                lastPost = DmsFixtures.post(id = "p1", content = "<p>Hello <strong>direct</strong></p>"),
                isUnread = true,
            ),
            DmsFixtures.conversation(
                id = "d2",
                participants = listOf("Alice", "Bob", "Carol", "Dave").map { DmsFixtures.author(it, it) },
                lastPost = DmsFixtures.post(id = "p2", content = "<p>Group talk</p>"),
            ),
            DmsFixtures.conversation(
                id = "d3",
                participants = listOf(DmsFixtures.author("9", "Silent")),
                lastPost = null,
            ),
        )

    private val chats =
        listOf(
            DmsFixtures.chat(id = "c1", participant = DmsFixtures.author("2", "Lain"), unreadCount = 3),
            DmsFixtures.chat(
                id = "c2",
                participant = DmsFixtures.author("3", "Eiri"),
                lastMessage = DmsFixtures.message(content = "", attachment = DmsFixtures.attachment()),
            ),
            DmsFixtures.chat(id = "c3", participant = DmsFixtures.author("4", "Navi"), lastMessage = null),
        )

    private fun states(refresh: LoadState) =
        LoadStates(
            refresh = refresh,
            prepend = LoadState.NotLoading(endOfPaginationReached = true),
            append = LoadState.NotLoading(endOfPaginationReached = true),
        )

    private fun show(
        section: MessagesSection = MessagesSection.Conversations,
        hasChats: Boolean = false,
        shownConversations: List<ConversationSummary> = conversations,
        shownChats: List<Chat> = chats,
        refresh: LoadState = LoadState.NotLoading(endOfPaginationReached = false),
        offersChats: State<Boolean> = mutableStateOf(hasChats),
    ) {
        compose.setContent {
            val conversationItems =
                flowOf(
                    PagingData.from(shownConversations, states(refresh)),
                ).collectAsLazyPagingItems()
            val chatItems = flowOf(PagingData.from(shownChats, states(refresh))).collectAsLazyPagingItems()
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    MessagesScreen(
                        state = MessagesUiState(hasChats = offersChats.value, section = section),
                        conversations = conversationItems,
                        chats = chatItems,
                        now = DmsFixtures.now,
                        actions = actions,
                    )
                }
            }
        }
    }

    @Test
    fun `starts with its header`() {
        show()
        compose.onNodeWithText("> messages").assertIsDisplayed()
        assertTrue(top("> messages") < top("Group talk"))
    }

    @Test
    fun `starts with its header above the chats switcher`() {
        show(section = MessagesSection.Chats, hasChats = true)
        compose.onNodeWithText("> messages").assertIsDisplayed()
        val switcher = compose.onNodeWithContentDescription("chats").fetchSemanticsNode()
        assertTrue(top("> messages") < switcher.boundsInRoot.top)
    }

    @Test
    fun `shows the section glyphs with the new message glyph to their right`() {
        show(section = MessagesSection.Chats, hasChats = true)
        compose.onNodeWithContentDescription("conversations").assertIsDisplayed()
        compose.onNodeWithContentDescription("chats").assertIsDisplayed()
        compose.onNodeWithText("[chats]").assertDoesNotExist()
        compose.onNodeWithText("[new message]").assertDoesNotExist()
        val chatsLeft = compose.onNodeWithContentDescription("chats").getBoundsInRoot().left
        val newLeft = compose.onNodeWithContentDescription("new message").getBoundsInRoot().left
        assertTrue(newLeft > chatsLeft)
    }

    @Test
    fun `offers only the new message glyph without chats`() {
        show()
        compose.onNodeWithContentDescription("chats").assertDoesNotExist()
        compose.onNodeWithContentDescription("conversations").assertDoesNotExist()
        compose.onNodeWithContentDescription("new message").assertIsDisplayed().performClick()
        assertEquals(1, newMessages)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows the conversations with names, excerpts and the unread marker`() {
        show()
        compose.onNodeWithText("Lain, Eiri").assertIsDisplayed()
        compose.onNodeWithText("Hello direct").assertIsDisplayed()
        compose.onNodeWithText("Alice, Bob, Carol, Dave").assertIsDisplayed()
        compose.onNodeWithText("Group talk").assertIsDisplayed()
        compose.onNodeWithText("Silent").assertIsDisplayed()
        compose.onAllNodesWithContentDescription("unread").assertCountEquals(1)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws a custom emoji in a conversation's names as an image`() {
        val erin = DmsFixtures.author("5", "Erin :blob-cat:", listOf(DmsFixtures.blobCat))
        show(shownConversations = listOf(DmsFixtures.conversation(participants = listOf(erin))))
        compose.onNodeWithContentDescription(":blob-cat:", useUnmergedTree = true).assertExists()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws a custom emoji in a chat's name as an image`() {
        val erin = DmsFixtures.author("5", "Erin :blob-cat:", listOf(DmsFixtures.blobCat))
        show(
            section = MessagesSection.Chats,
            hasChats = true,
            shownChats = listOf(DmsFixtures.chat(participant = erin)),
        )
        compose.onNodeWithContentDescription(":blob-cat:", useUnmergedTree = true).assertExists()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `opens the thread at the last post of the conversation that was tapped`() {
        show()
        compose.onNodeWithText("Group talk").performClick()
        compose.onNodeWithText("Hello direct").performClick()
        assertEquals(listOf("p2", "p1"), threads)
    }

    @Test
    fun `does not let a conversation without a last post be tapped`() {
        show()
        compose.onNodeWithText("Silent").assertHasNoClickAction()
        assertEquals(emptyList(), threads)
    }

    @Test
    fun `shows the chats with names, handles, excerpts and unread badges`() {
        show(section = MessagesSection.Chats, hasChats = true)
        compose.onNodeWithText("Lain").assertIsDisplayed()
        compose.onNodeWithText("@user2@example.com").assertIsDisplayed()
        compose.onNodeWithText("Hello chat").assertIsDisplayed()
        compose.onNodeWithText("attachment").assertIsDisplayed()
        compose.onNodeWithText("Navi").assertIsDisplayed()
        compose.onNodeWithText("3").assertIsDisplayed()
        compose.onNodeWithContentDescription("3 unread").assertIsDisplayed()
        compose.onNodeWithText("Hello direct").assertDoesNotExist()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `opens the chat that was tapped`() {
        show(section = MessagesSection.Chats, hasChats = true)
        compose.onNodeWithText("Navi").performClick()
        compose.onNodeWithText("Eiri").performClick()
        assertEquals(listOf("c3", "c2"), chatsOpened)
    }

    @Test
    fun `offers no switch where there are no chats`() {
        show()
        compose.onNodeWithContentDescription("conversations").assertDoesNotExist()
        compose.onNodeWithContentDescription("chats").assertDoesNotExist()
    }

    @Test
    fun `offers a new message`() {
        val offersChats = mutableStateOf(false)
        show(offersChats = offersChats)
        compose.onNodeWithContentDescription("new message").assertIsDisplayed()
        compose.runOnIdle { offersChats.value = true }
        compose.onNodeWithContentDescription("chats").assertExists()
        compose.onNodeWithContentDescription("new message").assertIsDisplayed().performClick()
        assertEquals(1, newMessages)
    }

    @Test
    fun `marks the shown section`() {
        show(section = MessagesSection.Chats, hasChats = true)
        compose.onNodeWithContentDescription("chats").assertIsSelected()
        compose.onNodeWithContentDescription("conversations").assertIsNotSelected()
    }

    @Test
    fun `selects the section that was tapped`() {
        show(hasChats = true)
        compose.onNodeWithContentDescription("chats").performScrollTo().performClick()
        compose.onNodeWithContentDescription("conversations").performClick()
        assertEquals(listOf(MessagesSection.Chats, MessagesSection.Conversations), selected)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `says there are no conversations`() {
        show(shownConversations = emptyList())
        compose.onNodeWithText("nothing here yet").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `says there are no chats`() {
        show(section = MessagesSection.Chats, hasChats = true, shownChats = emptyList())
        compose.onNodeWithText("nothing here yet").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `says why the conversations failed to load and offers a retry`() {
        show(shownConversations = emptyList(), refresh = LoadState.Error(SessionErrorException(SessionError.NotFound)))
        compose.onNode(hasText("couldn’t load: not found")).assertIsDisplayed()
        compose.onNodeWithContentDescription("retry").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `says why the chats failed to load`() {
        show(
            section = MessagesSection.Chats,
            hasChats = true,
            shownChats = emptyList(),
            refresh = LoadState.Error(SessionErrorException(SessionError.Unsupported(capability = null))),
        )
        compose.onNode(hasText("couldn’t load: unsupported")).assertIsDisplayed()
    }

    @Test
    fun `shows no empty message while the list loads`() {
        show(shownConversations = emptyList(), refresh = LoadState.Loading)
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
        compose.onNode(progressBar).assertIsDisplayed()
    }

    @Test
    fun `shows no empty message while the chats load`() {
        show(section = MessagesSection.Chats, hasChats = true, shownChats = emptyList(), refresh = LoadState.Loading)
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
        compose.onNode(progressBar).assertIsDisplayed()
    }

    @Test
    fun `says a refresh of the conversations failed above them`() {
        show(refresh = LoadState.Error(SessionErrorException(SessionError.NotFound)))
        compose.onNodeWithText("couldn’t refresh: not found").assertIsDisplayed()
        compose.onNodeWithText("Group talk").assertIsDisplayed()
        assertTrue(top("couldn’t refresh: not found") < top("Group talk"))
    }

    @Test
    fun `says a refresh of the chats failed above them`() {
        show(
            section = MessagesSection.Chats,
            hasChats = true,
            refresh = LoadState.Error(SessionErrorException(SessionError.NotFound)),
        )
        compose.onNodeWithText("couldn’t refresh: not found").assertIsDisplayed()
        compose.onNodeWithText("Navi").assertIsDisplayed()
        assertTrue(top("couldn’t refresh: not found") < top("Navi"))
    }

    private fun top(text: String): Float {
        val node = compose.onNodeWithText(text).fetchSemanticsNode()
        return node.boundsInRoot.top
    }
}
