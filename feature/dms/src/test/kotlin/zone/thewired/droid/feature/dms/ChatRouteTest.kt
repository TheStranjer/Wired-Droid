package zone.thewired.droid.feature.dms

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.After
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.ChatMessage
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ChatRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val opened = mutableListOf<String>()
    private val profiles = mutableListOf<String>()
    private val tags = mutableListOf<String>()
    private val hubScope = CoroutineScope(SupervisorJob())

    @After
    fun tearDown() {
        hubScope.cancel()
    }

    private fun show(
        shown: List<ChatMessage> = listOf(DmsFixtures.message()),
        isUriOpenable: Boolean = true,
        awaitedText: String = "Hello chat",
    ) {
        session.directMessages.chatMessages = { _, _ -> Outcome.Success(Page(shown, next = null, previous = null)) }
        session.directMessages.chats = {
            Outcome.Success(Page(listOf(DmsFixtures.chat(id = "c1")), next = null, previous = null))
        }
        val viewModel =
            ChatViewModel(
                account = key.storageKey,
                chatId = "c1",
                sessions = SessionProvider { session },
                hub = StreamHub(sessions = SessionProvider { session }, scope = hubScope),
                savedState = SavedStateHandle(),
                log = compose.log,
            )
        val uriHandler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    require(isUriOpenable) { "Nothing opens $uri" }
                    opened += uri
                }
            }
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                WiredTheme {
                    ChatRoute(
                        account = key.storageKey,
                        chatId = "c1",
                        navigation = ChatNavigation(onOpenProfile = { profiles += it }, onOpenHashtag = { tags += it }),
                        onBack = {},
                        accountHandle = "@me@example.social",
                        viewModelFactory = viewModelFactory { initializer { viewModel } },
                    )
                }
            }
        }
        compose.waitUntilAtLeastOneExists(hasText(awaitedText, substring = true), timeoutMillis = WAIT_MILLIS)
    }

    private fun loadedMessages(): Int = session.directMessages.calls.count { call -> call == "chatMessages c1 null" }

    @Test
    fun `shows the messages under the handle of the other account`() {
        show()
        compose.waitUntilAtLeastOneExists(hasText("> @user2@example.com"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Hello chat").assertIsDisplayed()
        compose.onNodeWithContentDescription("send").assertIsNotEnabled()
    }

    @Test
    fun `opens the profile of the other account from the header`() {
        show()
        compose.waitUntilAtLeastOneExists(hasText("> @user2@example.com"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("> @user2@example.com").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { profiles.isNotEmpty() }
        assertEquals(listOf("2"), profiles)
        assertEquals(emptyList(), tags)
    }

    @Test
    fun `sends what was typed`() {
        session.directMessages.sendChatMessage = { _, _ -> Outcome.Success(DmsFixtures.message(id = "m9")) }
        show()
        compose.onNode(hasSetTextAction()).performTextInput("hello")
        compose.onNodeWithContentDescription("send").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "sendChatMessage c1 hello" in session.directMessages.calls }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { loadedMessages() == 2 }
    }

    @Test
    fun `loads the messages again in place after a send`() {
        session.directMessages.sendChatMessage = { _, _ -> Outcome.Success(DmsFixtures.message(id = "m9")) }
        show()
        compose.onNode(hasSetTextAction()).performTextInput("hello")
        compose.onNodeWithContentDescription("send").performClick()
        compose.onNodeWithText("Hello chat").assertIsDisplayed()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { loadedMessages() == 2 }
        compose.onNodeWithText("Hello chat").assertIsDisplayed()
    }

    @Test
    fun `loads the messages again when the chat is updated`() {
        val stream = MutableSharedFlow<StreamEvent>(extraBufferCapacity = 1)
        session.streaming.events = { stream }
        show()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { stream.subscriptionCount.value > 0 }
        val theirs = DmsFixtures.message(id = "m5")
        assertTrue(stream.tryEmit(StreamEvent.ChatUpdated(DmsFixtures.chat(id = "c1", lastMessage = theirs))))
        // The event crosses from the hub's thread to the main looper, which only waiting for idle runs.
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            compose.waitForIdle()
            loadedMessages() == 2
        }
        compose.onNodeWithText("Hello chat").assertIsDisplayed()
    }

    @Test
    fun `pulling down loads the messages again`() {
        show(shown = listOf(DmsFixtures.message(), DmsFixtures.message(id = "m2", content = "<p>Second one</p>")))
        compose.onNode(hasScrollToIndexAction()).performTouchInput { swipeDown() }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            compose.waitForIdle()
            loadedMessages() == 2
        }
    }

    @Test
    fun `says so when sending fails`() {
        session.directMessages.sendChatMessage = { _, _ -> Outcome.Failure(SessionError.NotFound) }
        show()
        compose.onNode(hasSetTextAction()).performTextInput("hello")
        compose.onNodeWithContentDescription("send").performClick()
        compose.waitUntilAtLeastOneExists(hasText("that did not work"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("that did not work").assertIsDisplayed()
    }

    @Test
    fun `opens a web address outside the app`() {
        val content = """<p>See <a href="https://x.example/p">page</a></p>"""
        show(shown = listOf(DmsFixtures.message(content = content)), awaitedText = "See")
        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { opened.isNotEmpty() }
        assertEquals(listOf("https://x.example/p"), opened)
    }

    @Test
    fun `says so when nothing can open a web address`() {
        val content = """<p>See <a href="https://x.example/p">page</a></p>"""
        show(shown = listOf(DmsFixtures.message(content = content)), isUriOpenable = false, awaitedText = "See")
        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()
        compose.waitUntilAtLeastOneExists(hasText("that did not work"), timeoutMillis = WAIT_MILLIS)
        assertEquals(emptyList(), opened)
    }
}

/** How long a test lets the view model and the pager do their work on their own threads before it gives up. */
private const val WAIT_MILLIS = 10_000L
