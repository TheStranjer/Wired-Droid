package zone.thewired.droid.feature.dms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.ChatMessage
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ChatScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val field = TextFieldState()
    private var sends = 0
    private val links = mutableListOf<RichLink>()
    private val attachments = mutableListOf<MediaAttachment>()
    private var participantOpens = 0
    private var refreshes = 0
    private var backs = 0

    private val actions =
        ChatActions(
            draft = field,
            onSend = { sends++ },
            onLinkClick = { links += it },
            onOpenAttachment = { attachments += it },
            onOpenParticipant = { participantOpens++ },
            onRefresh = { refreshes++ },
            onBack = { backs++ },
        )

    private val newest = DmsFixtures.message(id = "m3", authorId = DmsFixtures.OWN_ID, content = "<p>Mine, newest</p>")
    private val middle = DmsFixtures.message(id = "m2", authorId = "2", content = "<p>Theirs, middle</p>")
    private val oldest =
        DmsFixtures.message(
            id = "m1",
            authorId = "2",
            content = "",
            attachment = DmsFixtures.attachment(),
        )
    private val messages = listOf(newest, middle, oldest)

    /** Thirty messages, more than fit on the screen, newest first. */
    private val history = List(30) { DmsFixtures.message(id = "h$it", content = "<p>Earlier $it</p>") }

    private fun show(
        shown: List<ChatMessage> = messages,
        handle: String? = "@user2@example.com",
        draft: String = "",
        isSending: Boolean = false,
        refresh: LoadState = LoadState.NotLoading(endOfPaginationReached = false),
        notice: String? = null,
        accountHandle: String? = "@me@example.social",
    ) {
        field.setTextAndPlaceCursorAtEnd(draft)
        val states =
            LoadStates(
                refresh = refresh,
                prepend = LoadState.NotLoading(endOfPaginationReached = true),
                append = LoadState.NotLoading(endOfPaginationReached = true),
            )
        compose.setContent {
            val items = flowOf(PagingData.from(shown, states)).collectAsLazyPagingItems()
            val snackbar = remember { SnackbarHostState() }
            notice?.let { LaunchedEffect(it) { snackbar.showSnackbar(it) } }
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    ChatScreen(
                        messages = items,
                        state =
                            ChatUiState(
                                ownId = DmsFixtures.OWN_ID,
                                handle = handle,
                                isSending = isSending,
                                accountHandle = accountHandle,
                            ),
                        now = DmsFixtures.now,
                        actions = actions,
                        snackbar = snackbar,
                    )
                }
            }
        }
    }

    private fun bounds(text: String) = compose.onNodeWithText(text).fetchSemanticsNode().boundsInRoot

    @Test
    fun `shows own and other messages with an attachment under the handle`() {
        show()
        compose.onNodeWithText("> @user2@example.com").assertIsDisplayed()
        compose.onNodeWithText("Mine, newest").assertIsDisplayed()
        compose.onNodeWithText("Theirs, middle").assertIsDisplayed()
        compose.onNodeWithContentDescription("A chat picture").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `puts the newest message at the bottom`() {
        show()
        assertTrue(bounds("Mine, newest").top > bounds("Theirs, middle").top)
        val picture = compose.onNodeWithContentDescription("A chat picture").fetchSemanticsNode()
        val pictureBounds = picture.boundsInRoot
        assertTrue(bounds("Theirs, middle").top > pictureBounds.top)
    }

    @Test
    fun `aligns own messages to the right and the others' to the left`() {
        show()
        val own = bounds("Mine, newest")
        val other = bounds("Theirs, middle")
        assertTrue(own.right > other.right)
        assertTrue(own.left > other.left)
    }

    @Test
    fun `shows no handle while the other account is unknown`() {
        show(handle = null)
        compose.onNodeWithText("> @user2@example.com").assertDoesNotExist()
        compose.onNodeWithText("Mine, newest").assertIsDisplayed()
    }

    @Test
    fun `opens the profile from the header`() {
        show()
        compose.onNodeWithText("> @user2@example.com").performClick()
        assertEquals(1, participantOpens)
    }

    @Test
    fun `shows the active account and goes back`() {
        show(accountHandle = "@me@example.social")
        compose.onNodeWithText("@me@example.social").assertIsDisplayed()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, backs)
        assertEquals(0, participantOpens)
    }

    @Test
    fun `shows a plain title while the other account is unknown`() {
        show(handle = null)
        compose.onNodeWithText("> chat").assertIsDisplayed().performClick()
        assertEquals(0, participantOpens)
    }

    @Test
    fun `opens the file of a message`() {
        show()
        compose.onNodeWithContentDescription("A chat picture").performClick()
        assertEquals(listOf(DmsFixtures.attachment()), attachments)
    }

    @Test
    fun `reports a tapped link`() {
        val link = DmsFixtures.message(content = """<p>See <a href="https://x.example/p">page</a></p>""")
        show(shown = listOf(link))
        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()
        assertEquals(listOf<RichLink>(RichLink.Url("https://x.example/p")), links)
    }

    @Test
    fun `keeps exactly what is typed in the field`() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("hello there")
        compose.onNode(hasSetTextAction()).assertTextEquals("hello there")
        assertEquals("hello there", field.text.toString())
        compose.onNodeWithContentDescription("send").assertIsEnabled()
    }

    @Test
    fun `shows the hint in an empty field`() {
        show()
        compose.onNode(hasText("message")).assertIsDisplayed()
    }

    @Test
    fun `sends the draft`() {
        show(draft = "hello")
        compose.onNodeWithContentDescription("send").assertIsEnabled().performClick()
        assertEquals(1, sends)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `cannot send a blank draft`() {
        show(draft = "  ")
        compose.onNodeWithContentDescription("send").assertIsNotEnabled()
    }

    @Test
    fun `cannot send while a message is on its way`() {
        show(draft = "hello", isSending = true)
        compose.onNodeWithContentDescription("send").assertIsNotEnabled()
    }

    @Test
    fun `says there are no messages`() {
        show(shown = emptyList())
        compose.onNodeWithText("nothing here yet").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `says why the messages failed to load and offers a retry`() {
        show(shown = emptyList(), refresh = LoadState.Error(SessionErrorException(SessionError.Network("down"))))
        compose.onNode(hasText("couldn’t load: network")).assertIsDisplayed()
        compose.onNodeWithContentDescription("retry").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `says a refresh failed next to the newest message`() {
        show(refresh = LoadState.Error(SessionErrorException(SessionError.Network("down"))))
        compose.onNodeWithText("couldn’t refresh: network").assertIsDisplayed()
        assertTrue(bounds("couldn’t refresh: network").top > bounds("Mine, newest").top)
    }

    /** Shows [history]; the returned function then delivers a message newer than all of it. */
    private fun showHistory(): () -> Unit {
        val pages = MutableStateFlow(PagingData.from(history))
        compose.setContent {
            WiredTheme(ThemeName.Wired) {
                ChatScreen(
                    messages = pages.collectAsLazyPagingItems(),
                    state = ChatUiState(ownId = DmsFixtures.OWN_ID, handle = null, isSending = false),
                    now = DmsFixtures.now,
                    actions = actions,
                    snackbar = remember { SnackbarHostState() },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("Earlier 0"))
        return {
            val arrival = DmsFixtures.message(id = "m9", content = "<p>Just arrived</p>")
            pages.value = PagingData.from(listOf(arrival) + history)
            compose.waitForIdle()
        }
    }

    @Test
    fun `brings a new message into view for a reader at the bottom`() {
        val deliver = showHistory()
        deliver()
        compose.onNodeWithText("Just arrived").assertIsDisplayed()
    }

    @Test
    fun `leaves a reader who scrolled away where they are when a message arrives`() {
        val deliver = showHistory()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(20)
        deliver()
        compose.onNodeWithText("Earlier 20").assertIsDisplayed()
        compose.onNodeWithText("Just arrived").assertDoesNotExist()
    }

    @Test
    fun `shows a progress bar while the first messages load`() {
        show(shown = emptyList(), refresh = LoadState.Loading)
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).assertIsDisplayed()
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
    }

    @Test
    fun `pulling down asks for a refresh`() {
        show(shown = listOf(newest))
        compose.onNode(hasScrollToIndexAction()).performTouchInput { swipeDown() }
        compose.waitForIdle()
        assertEquals(1, refreshes)
    }

    @Test
    fun `shows a notice in the snackbar`() {
        show(notice = "that did not work")
        compose.onNodeWithText("that did not work").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }
}
