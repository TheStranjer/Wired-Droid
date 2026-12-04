package zone.thewired.droid.feature.dms

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.ChatMessage
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val older = DmsFixtures.message(id = "m1")
    private val newer = DmsFixtures.message(id = "m2", authorId = DmsFixtures.OWN_ID, content = "<p>Hello back</p>")
    private val sent = DmsFixtures.message(id = "m3", authorId = DmsFixtures.OWN_ID, content = "<p>hello</p>")
    private val stream = MutableSharedFlow<StreamEvent>()
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.directMessages.chatMessages = { _, _ -> page(newer, older) }
        session.streaming.events = { stream }
    }

    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    private fun page(vararg messages: ChatMessage): Outcome<Page<ChatMessage>> =
        Outcome.Success(Page(messages.toList(), next = null, previous = null))

    private fun newViewModel(
        sessions: SessionProvider = SessionProvider { session },
        account: String = key.storageKey,
        log: LogSink = diagnostics.log,
    ) = ChatViewModel(
        account = account,
        chatId = "c1",
        sessions = sessions,
        hub = StreamHub(sessions = sessions, scope = hubScope),
        savedState = SavedStateHandle(),
        log = log,
    )

    /** Types [text] into the draft as the screen's field would, and lets the snapshot's observers see it. */
    private fun ChatViewModel.type(text: String) {
        draft.setTextAndPlaceCursorAtEnd(text)
        Snapshot.sendApplyNotifications()
    }

    /** What the draft holds now. */
    private fun ChatViewModel.typed(): String = draft.text.toString()

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: ChatViewModel): List<ChatEvent> {
        val events = mutableListOf<ChatEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    @Test
    fun `loads the first page of messages of the chat`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(listOf(newer, older), viewModel.messages.asSnapshot())
            assertEquals(1, session.directMessages.calls.count { it == "chatMessages c1 null" })
        }

    @Test
    fun `knows the account that reads`() =
        runTest(dispatcher) {
            assertEquals("1", newViewModel().state.value.ownId)
            assertEquals("", newViewModel(account = "garbage").state.value.ownId)
        }

    @Test
    fun `the state starts with the reader's id and nothing else`() =
        runTest(dispatcher) {
            assertEquals(ChatUiState(ownId = "1"), newViewModel().state.value)
        }

    @Test
    fun `opening the participant still works after the state holds its handle`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val lain = DmsFixtures.author(id = "2", name = "Lain")
            session.directMessages.chats = {
                Outcome.Success(Page(listOf(DmsFixtures.chat(id = "c1", participant = lain)), null, null))
            }
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            val events = collectEvents(viewModel)
            assertEquals(lain.handle.toString(), viewModel.state.value.handle)
            assertTrue(lines.contains("participant: ${lain.handle}"))
            viewModel.onOpenParticipant()
            runCurrent()
            assertEquals(listOf<ChatEvent>(ChatEvent.OpenProfile(lain.id)), events)
        }

    @Test
    fun `takes the other account from the matching chat`() =
        runTest(dispatcher) {
            val lain = DmsFixtures.author(id = "2", name = "Lain")
            session.directMessages.chats = {
                val others = DmsFixtures.chat(id = "c0", participant = DmsFixtures.author(id = "3", name = "Eiri"))
                Outcome.Success(Page(listOf(others, DmsFixtures.chat(id = "c1", participant = lain)), null, null))
            }
            val viewModel = newViewModel()
            assertNull(viewModel.state.value.handle)
            runCurrent()
            assertEquals(lain.handle.toString(), viewModel.state.value.handle)
        }

    @Test
    fun `leaves the other account unknown when the chat is not on the first page`() =
        runTest(dispatcher) {
            session.directMessages.chats = {
                Outcome.Success(Page(listOf(DmsFixtures.chat(id = "c0")), next = null, previous = null))
            }
            val viewModel = newViewModel()
            runCurrent()
            assertNull(viewModel.state.value.handle)
        }

    @Test
    fun `leaves the other account unknown when the chats fail`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            assertNull(viewModel.state.value.handle)
            assertEquals(listOf("chats null"), session.directMessages.calls)
        }

    @Test
    fun `leaves the other account unknown without a session`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            runCurrent()
            assertNull(viewModel.state.value.handle)
        }

    @Test
    fun `keeps what is typed`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.type("hel")
            assertEquals("hel", viewModel.typed())
        }

    /** Collects the view model's refresh requests as the route would; the list grows as they arrive. */
    private fun TestScope.collectRefreshes(viewModel: ChatViewModel): List<Unit> {
        val requests = mutableListOf<Unit>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.refreshRequests.collect { requests += it }
        }
        return requests
    }

    @Test
    fun `sends the trimmed draft, clears it and loads the messages again`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            val requests = collectRefreshes(viewModel)
            assertEquals(listOf(newer, older), viewModel.messages.asSnapshot())
            session.directMessages.sendChatMessage = { _, _ -> Outcome.Success(sent) }
            viewModel.type("  hello \n")
            viewModel.send()
            runCurrent()
            assertEquals("", viewModel.typed())
            assertEquals(false, viewModel.state.value.isSending)
            assertEquals(1, requests.size)
            assertTrue(lines.contains("refresh requested (message sent)"))
            assertEquals(1, session.directMessages.calls.count { it == "sendChatMessage c1 hello" })
        }

    @Test
    fun `keeps what was typed while the message was on its way`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            session.directMessages.sendChatMessage = { _, _ -> Outcome.Success(sent) }
            viewModel.type("hello")
            viewModel.send()
            viewModel.type("hello again")
            runCurrent()
            assertEquals("hello again", viewModel.typed())
        }

    @Test
    fun `keeps the draft and says so when sending fails`() =
        runTest(dispatcher) {
            session.directMessages.sendChatMessage = { _, _ -> Outcome.Failure(SessionError.Unauthorized) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.type("hello")
            viewModel.send()
            runCurrent()
            assertEquals("hello", viewModel.typed())
            assertEquals(false, viewModel.state.value.isSending)
            assertEquals(listOf<ChatEvent>(ChatEvent.ShowError(SessionError.Unauthorized)), events)
        }

    @Test
    fun `leaves breadcrumbs for a send and a failed send`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            session.directMessages.sendChatMessage = { _, _ -> Outcome.Success(sent) }
            // The lookup of the other account leaves its own breadcrumb; only the sends' are checked here.
            runCurrent()
            lines.clear()
            viewModel.type("hello")
            viewModel.send()
            runCurrent()
            session.directMessages.sendChatMessage = { _, _ -> Outcome.Failure(SessionError.Unauthorized) }
            viewModel.type("hello again")
            viewModel.send()
            runCurrent()
            assertEquals(listOf("send requested (5 chars)", "message sent"), lines.take(2))
            assertTrue(lines.contains("send requested (11 chars)"))
            assertTrue(lines.any { it.startsWith("send failed:") })
            assertTrue(lines.none { it.contains("hello") })
        }

    @Test
    fun `leaves breadcrumbs for the pages of the messages`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            viewModel.messages.asSnapshot()
            assertTrue(lines.contains("page requested (first)"))
            assertTrue(lines.contains("page arrived: 2 items, next cursor absent"))
        }

    @Test
    fun `leaves breadcrumbs when the pages cannot be loaded`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel =
                newViewModel(sessions = SessionProvider { null }, log = LogSink { _, _, message -> lines += message })
            viewModel.messages.asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT })
            assertTrue(lines.contains("no session for the account"))
        }

    @Test
    fun `leaves a breadcrumb when a page fails`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            session.directMessages.chatMessages = { _, _ -> Outcome.Failure(SessionError.Unauthorized) }
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            viewModel.messages.asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT })
            assertTrue(lines.any { it.startsWith("page failed:") })
        }

    @Test
    fun `says so when sending without a session`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val events = collectEvents(viewModel)
            viewModel.type("hello")
            viewModel.send()
            runCurrent()
            assertEquals("hello", viewModel.typed())
            assertEquals(listOf<ChatEvent>(ChatEvent.ShowError(SessionError.Unauthorized)), events)
        }

    @Test
    fun `sends nothing for a blank draft`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.send()
            viewModel.type(" \n\t ")
            viewModel.send()
            runCurrent()
            assertEquals(emptyList(), session.directMessages.calls.filter { it.startsWith("sendChatMessage") })
            assertEquals(false, viewModel.state.value.isSending)
        }

    @Test
    fun `sends once while a message is on its way`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<ChatMessage>>()
            session.directMessages.sendChatMessage = { _, _ -> answer.await() }
            val viewModel = newViewModel()
            viewModel.type("hello")
            viewModel.send()
            viewModel.send()
            runCurrent()
            assertEquals(true, viewModel.state.value.isSending)
            assertEquals(1, session.directMessages.calls.count { it.startsWith("sendChatMessage") })
            answer.complete(Outcome.Success(sent))
            runCurrent()
            assertEquals(false, viewModel.state.value.isSending)
        }

    @Test
    fun `answers each kind of link`() =
        runTest(dispatcher) {
            session.search.resolveAccount = { Outcome.Success(DmsFixtures.author(id = "9", name = "Lain")) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onLinkClick(RichLink.Url(url = "https://x.example/p"))
            viewModel.onLinkClick(RichLink.Mention(url = "https://x.example/@lain", text = "@lain"))
            viewModel.onLinkClick(RichLink.Hashtag(name = "wired", url = "https://x.example/tags/wired"))
            runCurrent()
            assertEquals(
                listOf(
                    ChatEvent.OpenUrl("https://x.example/p"),
                    ChatEvent.OpenHashtag("wired"),
                    ChatEvent.OpenProfile("9"),
                ),
                events,
            )
            assertEquals(listOf("resolveAccount https://x.example/@lain"), session.search.calls)
        }

    /** The events a tap on a mention of `https://x.example/@lain` leads to. */
    private fun TestScope.tapMention(sessions: SessionProvider = SessionProvider { session }): List<ChatEvent> {
        val viewModel = newViewModel(sessions = sessions)
        val events = collectEvents(viewModel)
        viewModel.onLinkClick(RichLink.Mention(url = "https://x.example/@lain", text = "@lain"))
        runCurrent()
        return events
    }

    @Test
    fun `a mention the server does not know opens its page`() =
        runTest(dispatcher) {
            session.search.resolveAccount = { Outcome.Failure(SessionError.NotFound) }
            assertEquals(listOf<ChatEvent>(ChatEvent.OpenUrl("https://x.example/@lain")), tapMention())
        }

    @Test
    fun `a mention that fails to resolve shows the error`() =
        runTest(dispatcher) {
            session.search.resolveAccount = { Outcome.Failure(SessionError.Network("down")) }
            assertEquals(listOf<ChatEvent>(ChatEvent.ShowError(SessionError.Network("down"))), tapMention())
        }

    @Test
    fun `a mention without a session shows signed out`() =
        runTest(dispatcher) {
            val events = tapMention(sessions = SessionProvider { null })
            assertEquals(listOf<ChatEvent>(ChatEvent.ShowError(SessionError.Unauthorized)), events)
        }

    @Test
    fun `opens the profile of the other account`() =
        runTest(dispatcher) {
            val lain = DmsFixtures.author(id = "2", name = "Lain")
            session.directMessages.chats = {
                Outcome.Success(Page(listOf(DmsFixtures.chat(id = "c1", participant = lain)), null, null))
            }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onOpenParticipant()
            runCurrent()
            assertEquals(listOf<ChatEvent>(ChatEvent.OpenProfile("2")), events)
        }

    @Test
    fun `does nothing for the other account while it is unknown`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val events = collectEvents(viewModel)
            viewModel.onOpenParticipant()
            runCurrent()
            assertEquals(emptyList(), events)
        }

    @Test
    fun `opens the file of a message`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            val attachment = DmsFixtures.attachment()
            viewModel.onOpenAttachment(attachment)
            runCurrent()
            assertEquals(listOf<ChatEvent>(ChatEvent.OpenUrl(attachment.url)), events)
        }

    @Test
    fun `loads the messages again when its own chat is updated`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            val requests = collectRefreshes(viewModel)
            runCurrent()
            stream.emit(StreamEvent.ChatUpdated(DmsFixtures.chat(id = "c1", lastMessage = older)))
            runCurrent()
            assertEquals(1, requests.size)
            assertTrue(lines.contains("refresh requested (chat updated)"))
        }

    @Test
    fun `skips the stream's echo of its own message`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val echoed = DmsFixtures.message(id = "m9", authorId = DmsFixtures.OWN_ID)
            session.directMessages.sendChatMessage = { _, _ -> Outcome.Success(echoed) }
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            val requests = collectRefreshes(viewModel)
            viewModel.type("hello")
            viewModel.send()
            runCurrent()
            assertEquals(1, requests.size)
            stream.emit(StreamEvent.ChatUpdated(DmsFixtures.chat(id = "c1", lastMessage = echoed)))
            runCurrent()
            assertEquals(1, requests.size)
            assertTrue(lines.contains("chat update is our own message, skipped"))
        }

    @Test
    fun `loads again for an update without a last message`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val requests = collectRefreshes(viewModel)
            runCurrent()
            stream.emit(StreamEvent.ChatUpdated(DmsFixtures.chat(id = "c1", lastMessage = null)))
            runCurrent()
            assertEquals(1, requests.size)
        }

    @Test
    fun `keeps the messages when another chat is updated`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val requests = collectRefreshes(viewModel)
            runCurrent()
            stream.emit(StreamEvent.ChatUpdated(DmsFixtures.chat(id = "c2")))
            runCurrent()
            assertEquals(0, requests.size)
        }

    @Test
    fun `does not listen for live updates without a valid account`() =
        runTest(dispatcher) {
            newViewModel(account = "garbage").run { runCurrent() }
            assertEquals(emptyList(), session.streaming.calls)
        }
}
