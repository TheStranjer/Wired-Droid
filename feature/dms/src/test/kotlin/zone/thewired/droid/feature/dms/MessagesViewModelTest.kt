package zone.thewired.droid.feature.dms

import androidx.paging.LoadState
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.LoadErrorHandler
import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MessagesViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val withChats =
        FakeAccountSession(account = key, capabilities = Capabilities(setOf(Capability.ChatMessages)))
    private val withoutChats = FakeAccountSession(account = key)
    private val firstConversation = DmsFixtures.conversation(id = "d1")
    private val secondConversation = DmsFixtures.conversation(id = "d2", isUnread = true)
    private val firstChat = DmsFixtures.chat(id = "c1", unreadCount = 3)
    private val secondChat = DmsFixtures.chat(id = "c2")
    private val stream = MutableSharedFlow<StreamEvent>()
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        withChats.streaming.events = { stream }
        withoutChats.streaming.events = { stream }
        listOf(withChats, withoutChats).forEach { session ->
            session.directMessages.conversations = {
                Outcome.Success(Page(listOf(firstConversation, secondConversation), next = null, previous = null))
            }
        }
        withChats.directMessages.chats = {
            Outcome.Success(Page(listOf(firstChat, secondChat), next = null, previous = null))
        }
    }

    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    private fun newViewModel(
        session: FakeAccountSession? = withChats,
        account: String = key.storageKey,
        log: LogSink = diagnostics.log,
    ) = MessagesViewModel(
        account = account,
        sessions = SessionProvider { session },
        hub = StreamHub(sessions = SessionProvider { session }, scope = hubScope),
        log = log,
    )

    @Test
    fun `the state starts on conversations without chats`() =
        runTest(dispatcher) {
            assertEquals(MessagesUiState(), newViewModel(withChats).state.value)
        }

    @Test
    fun `starts on chats when the server has them`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(withChats)
            runCurrent()
            assertEquals(true, viewModel.state.value.hasChats)
            assertEquals(MessagesSection.Chats, viewModel.state.value.section)
        }

    @Test
    fun `starts on conversations when the server has no chats`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(withoutChats)
            runCurrent()
            assertEquals(false, viewModel.state.value.hasChats)
            assertEquals(MessagesSection.Conversations, viewModel.state.value.section)
        }

    @Test
    fun `starts on conversations until the session is known`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(withChats)
            assertEquals(false, viewModel.state.value.hasChats)
            assertEquals(MessagesSection.Conversations, viewModel.state.value.section)
        }

    @Test
    fun `starts on conversations without a session`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(session = null)
            runCurrent()
            assertEquals(false, viewModel.state.value.hasChats)
            assertEquals(MessagesSection.Conversations, viewModel.state.value.section)
        }

    @Test
    fun `starts on conversations when the account key is malformed`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(account = "garbage")
            runCurrent()
            assertEquals(MessagesSection.Conversations, viewModel.state.value.section)
        }

    @Test
    fun `switches between the sections where there are chats`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(withChats)
            runCurrent()
            viewModel.selectSection(MessagesSection.Conversations)
            runCurrent()
            assertEquals(MessagesSection.Conversations, viewModel.state.value.section)
            viewModel.selectSection(MessagesSection.Chats)
            runCurrent()
            assertEquals(MessagesSection.Chats, viewModel.state.value.section)
        }

    @Test
    fun `stays on conversations where there are no chats`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(withoutChats)
            runCurrent()
            viewModel.selectSection(MessagesSection.Chats)
            runCurrent()
            assertEquals(MessagesSection.Conversations, viewModel.state.value.section)
        }

    @Test
    fun `loads the conversations`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(withChats)
            assertEquals(listOf(firstConversation, secondConversation), viewModel.conversations.asSnapshot())
            assertEquals(listOf("conversations null"), withChats.directMessages.calls)
        }

    @Test
    fun `loads the chats`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(withChats)
            assertEquals(listOf(firstChat, secondChat), viewModel.chats.asSnapshot())
            assertEquals(listOf("chats null"), withChats.directMessages.calls)
        }

    @Test
    fun `fails the chats as unsupported where there are none`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(withoutChats)
            val failure = loadError { viewModel.chats.asSnapshot(it) }
            assertIs<SessionError.Unsupported>(assertIs<SessionErrorException>(failure).error)
        }

    @Test
    fun `fails the load as unauthorized without a session`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(session = null)
            val failure = loadError { viewModel.conversations.asSnapshot(it) }
            assertEquals(SessionError.Unauthorized, assertIs<SessionErrorException>(failure).error)
        }

    @Test
    fun `leaves breadcrumbs for a page and a failure`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val log = LogSink { _, _, message -> lines += message }
            newViewModel(log = log).conversations.asSnapshot()
            withChats.directMessages.conversations = { Outcome.Failure(SessionError.Unauthorized) }
            val failing = newViewModel(log = log)
            assertIs<SessionErrorException>(loadError { failing.conversations.asSnapshot(it) })
            failing.selectSection(MessagesSection.Conversations)
            assertTrue(lines.any { it.startsWith("page requested (") })
            assertTrue(lines.any { it == "page arrived: 2 items, next cursor absent" })
            assertTrue(lines.any { it.startsWith("page failed:") })
            assertEquals(listOf("section switched to Conversations"), lines.filter { it.startsWith("section") })
        }

    @Test
    fun `loads the conversations again once after a burst of updates`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.conversations.asSnapshot()
            runCurrent()
            repeat(3) { stream.emit(StreamEvent.ConversationUpdated(secondConversation)) }
            advanceTimeBy(1_001)
            runCurrent()
            assertEquals(listOf(firstConversation, secondConversation), viewModel.conversations.asSnapshot())
            assertEquals(2, withChats.directMessages.calls.count { it == "conversations null" })
        }

    @Test
    fun `loads the chats again once after a burst of updates`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.chats.asSnapshot()
            runCurrent()
            repeat(3) { stream.emit(StreamEvent.ChatUpdated(secondChat)) }
            advanceTimeBy(1_001)
            runCurrent()
            assertEquals(listOf(firstChat, secondChat), viewModel.chats.asSnapshot())
            assertEquals(2, withChats.directMessages.calls.count { it == "chats null" })
        }

    @Test
    fun `keeps the lists when an update is for the other list`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.conversations.asSnapshot()
            viewModel.chats.asSnapshot()
            runCurrent()
            stream.emit(StreamEvent.ChatUpdated(firstChat))
            advanceTimeBy(2_000)
            runCurrent()
            viewModel.conversations.asSnapshot()
            assertEquals(1, withChats.directMessages.calls.count { it == "conversations null" })
        }

    @Test
    fun `does not listen for live updates without a valid account`() =
        runTest(dispatcher) {
            newViewModel(account = "garbage").run { runCurrent() }
            assertEquals(emptyList(), withChats.streaming.calls)
        }

    /** The error that the first load of a list ended with; [snapshot] reads the list with the handler it is given. */
    private suspend fun loadError(snapshot: suspend (LoadErrorHandler) -> Unit): Throwable? {
        var failure: Throwable? = null
        snapshot(
            LoadErrorHandler { states ->
                failure = (states.refresh as? LoadState.Error)?.error
                ErrorRecovery.RETURN_CURRENT_SNAPSHOT
            },
        )
        return failure
    }
}
