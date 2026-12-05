package zone.thewired.droid.feature.notifications

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostNavigationEvent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelFollowRequestTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)
    private val author = SampleData.author("9")
    private val lines = mutableListOf<String>()
    private val log =
        LogSink { level, tag, message ->
            lines += message
            diagnostics.log.log(level, tag, message)
        }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.streaming.events = { emptyFlow() }
    }

    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    private fun newViewModel(sessions: SessionProvider = SessionProvider { session }): NotificationsViewModel {
        val hub = StreamHub(sessions = sessions, scope = hubScope)
        return NotificationsViewModel(
            account = key.storageKey,
            sessions = sessions,
            hub = hub,
            unread = UnreadNotifications(sessions = sessions, hub = hub, log = log),
            store = PostStore(sessions = sessions, scope = hubScope, log = log),
            signals = RefreshSignals(log),
            log = log,
        )
    }

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: NotificationsViewModel): List<PostNavigationEvent> {
        val events = mutableListOf<PostNavigationEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** The calls that answered follow requests, in order. */
    private fun answerCalls(): List<String> = session.notifications.calls.filter { it.contains("FollowRequest") }

    @Test
    fun `accepting a follow request shows it at once and tells the server`() =
        runTest(dispatcher) {
            val serverAnswer = CompletableDeferred<Outcome<Unit>>()
            session.notifications.authorizeFollowRequest = { serverAnswer.await() }
            val viewModel = newViewModel()
            viewModel.answerFollowRequest(author, FollowAnswer.Accepted)
            runCurrent()
            // The server has not answered yet, and the screen already shows the answer.
            assertEquals(mapOf("9" to FollowAnswer.Accepted), viewModel.state.value.followAnswers)
            serverAnswer.complete(Outcome.Success(Unit))
            runCurrent()
            assertEquals(mapOf("9" to FollowAnswer.Accepted), viewModel.state.value.followAnswers)
            assertEquals(listOf("authorizeFollowRequest 9"), answerCalls())
            assertEquals(1, lines.count { it == "follow request answer requested (Accepted)" })
            assertEquals(1, lines.count { it == "follow request answered (Accepted)" })
        }

    @Test
    fun `rejecting a follow request tells the server`() =
        runTest(dispatcher) {
            session.notifications.rejectFollowRequest = { Outcome.Success(Unit) }
            val viewModel = newViewModel()
            viewModel.answerFollowRequest(author, FollowAnswer.Rejected)
            runCurrent()
            assertEquals(mapOf("9" to FollowAnswer.Rejected), viewModel.state.value.followAnswers)
            assertEquals(listOf("rejectFollowRequest 9"), answerCalls())
        }

    @Test
    fun `a refused answer lets the request wait again and says why`() =
        runTest(dispatcher) {
            session.notifications.authorizeFollowRequest = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.answerFollowRequest(author, FollowAnswer.Accepted)
            runCurrent()
            assertEquals(emptyMap(), viewModel.state.value.followAnswers)
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.NotFound)), events)
            assertEquals(1, lines.count { it == "follow request answer failed: NotFound" })
        }

    @Test
    fun `answering without a session says so`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val events = collectEvents(viewModel)
            viewModel.answerFollowRequest(author, FollowAnswer.Accepted)
            runCurrent()
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.Unauthorized)), events)
            assertEquals(emptyList(), answerCalls())
        }

    @Test
    fun `a request already answered is left alone`() =
        runTest(dispatcher) {
            session.notifications.authorizeFollowRequest = { Outcome.Success(Unit) }
            val viewModel = newViewModel()
            viewModel.answerFollowRequest(author, FollowAnswer.Accepted)
            runCurrent()
            viewModel.answerFollowRequest(author, FollowAnswer.Rejected)
            runCurrent()
            assertEquals(mapOf("9" to FollowAnswer.Accepted), viewModel.state.value.followAnswers)
            assertEquals(listOf("authorizeFollowRequest 9"), answerCalls())
        }
}
