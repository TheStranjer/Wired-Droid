package zone.thewired.droid.feature.dms

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.list.LocalTabReselections
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MessagesRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val went = mutableListOf<String>()
    private val hubScope = CoroutineScope(SupervisorJob())
    private val reselections = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private lateinit var session: FakeAccountSession

    private val navigation =
        MessagesNavigation(
            onOpenThread = { went += "thread $it" },
            onOpenChat = { went += "chat $it" },
            onNewMessage = { went += "new message" },
        )

    @After
    fun tearDown() {
        hubScope.cancel()
    }

    private fun show(hasChats: Boolean) {
        val features = if (hasChats) setOf(Capability.ChatMessages) else emptySet()
        session = FakeAccountSession(account = key, capabilities = Capabilities(features))
        session.directMessages.conversations = {
            Outcome.Success(Page(listOf(DmsFixtures.conversation()), next = null, previous = null))
        }
        session.directMessages.chats = {
            Outcome.Success(Page(listOf(DmsFixtures.chat()), next = null, previous = null))
        }
        val viewModel =
            MessagesViewModel(
                account = key.storageKey,
                sessions = SessionProvider { session },
                hub = StreamHub(sessions = SessionProvider { session }, scope = hubScope),
                log = compose.log,
            )
        compose.setContent {
            CompositionLocalProvider(LocalTabReselections provides reselections) {
                WiredTheme {
                    MessagesRoute(
                        account = key.storageKey,
                        navigation = navigation,
                        viewModelFactory = viewModelFactory { initializer { viewModel } },
                    )
                }
            }
        }
    }

    /** How many pages of conversations were asked for. */
    private fun conversationLoads(): Int = session.directMessages.calls.count { it.startsWith("conversations ") }

    /** How many pages of chats were asked for. */
    private fun chatLoads(): Int = session.directMessages.calls.count { it.startsWith("chats ") }

    @Test
    fun `tapping the tab again refreshes the conversations`() {
        show(hasChats = false)
        compose.waitUntilAtLeastOneExists(hasText("Hello direct"), timeoutMillis = WAIT_MILLIS)
        assertEquals(1, conversationLoads())
        compose.runOnIdle { reselections.tryEmit(Unit) }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { conversationLoads() == 2 }
    }

    @Test
    fun `tapping the tab again refreshes the chats when they are shown`() {
        show(hasChats = true)
        compose.waitUntilAtLeastOneExists(hasText("Hello chat"), timeoutMillis = WAIT_MILLIS)
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { conversationLoads() == 1 }
        assertEquals(1, chatLoads())
        compose.runOnIdle { reselections.tryEmit(Unit) }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { chatLoads() == 2 }
        compose.waitForIdle()
        assertEquals(1, conversationLoads())
    }

    @Test
    fun `shows the conversations of a server without chats`() {
        show(hasChats = false)
        compose.waitUntilAtLeastOneExists(hasText("Hello direct"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("chats").assertDoesNotExist()
    }

    @Test
    fun `opens the thread of a conversation`() {
        show(hasChats = false)
        compose.waitUntilAtLeastOneExists(hasText("Hello direct"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Hello direct").performClick()
        assertEquals(listOf("thread p1"), went)
    }

    @Test
    fun `starts on the chats of a server that has them and opens one`() {
        show(hasChats = true)
        compose.waitUntilAtLeastOneExists(hasText("Hello chat"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("chats").assertIsSelected()
        compose.onNodeWithText("Hello chat").performClick()
        assertEquals(listOf("chat c1"), went)
    }

    @Test
    fun `the new message button goes where the navigation says`() {
        show(hasChats = false)
        compose.onNodeWithContentDescription("new message").performClick()
        assertEquals(listOf("new message"), went)
    }

    @Test
    fun `switches to the conversations`() {
        show(hasChats = true)
        compose.waitUntilAtLeastOneExists(hasText("Hello chat"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("conversations").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Hello direct"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("conversations").assertIsSelected()
        compose.onNodeWithText("Hello direct").assertIsDisplayed()
    }
}

/** How long a test lets the view model and the pager do their work on their own threads before it gives up. */
private const val WAIT_MILLIS = 10_000L
