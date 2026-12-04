package zone.thewired.droid.feature.thread

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.refresh.RefreshSignal
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** What the thread does when a post is published while it is open. */
@OptIn(ExperimentalCoroutinesApi::class)
class ThreadViewModelPublishTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val ancestor = SampleData.post("1")
    private val focus = SampleData.post("2").copy(replyToId = "1")
    private val reply = SampleData.post("3").copy(replyToId = "2")
    private val thread = PostThread(ancestors = listOf(ancestor), focus = focus, descendants = listOf(reply))
    private val ownReply = SampleData.post("4").copy(replyToId = "2")
    private val signals = RefreshSignals(diagnostics.log)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.timelines.thread = { Outcome.Success(thread) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.newViewModel(): ThreadViewModel {
        val sessions = SessionProvider { session }
        return ThreadViewModel(
            account = key.storageKey,
            postId = "2",
            sessions = sessions,
            store = PostStore(sessions = sessions, scope = backgroundScope, log = diagnostics.log),
            signals = signals,
            log = diagnostics.log,
        )
    }

    /** Publishes [post] as [account] and lets the view model act on it. */
    private fun TestScope.publish(
        post: Post,
        account: AccountKey = key,
    ) {
        signals.emit(RefreshSignal.PostPublished(account = account, post = post))
        runCurrent()
    }

    /** The thread the view model shows, which must be loaded. */
    private fun ThreadViewModel.shown(): PostThread = assertIs<ThreadUiState.Loaded>(state.value).thread

    @Test
    fun `shows the account's own reply at once and fetches the thread again`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            val gate = CompletableDeferred<Outcome<PostThread>>()
            session.timelines.thread = { gate.await() }
            publish(ownReply)
            val withOwn = thread.copy(descendants = listOf(reply, ownReply))
            assertEquals(ThreadUiState.Loaded(withOwn, isRefreshing = true), viewModel.state.value)
            assertEquals(listOf("thread 2", "thread 2"), session.timelines.calls)
            val newer = withOwn.copy(descendants = listOf(ownReply, reply))
            gate.complete(Outcome.Success(newer))
            runCurrent()
            assertEquals(ThreadUiState.Loaded(newer), viewModel.state.value)
        }

    @Test
    fun `ignores a post that answers something else`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            publish(ownReply.copy(replyToId = "99"))
            publish(ownReply.copy(replyToId = null))
            assertEquals(ThreadUiState.Loaded(thread), viewModel.state.value)
            assertEquals(listOf("thread 2"), session.timelines.calls)
        }

    @Test
    fun `ignores another account's post`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            publish(ownReply, account = key.copy(userId = "other"))
            assertEquals(ThreadUiState.Loaded(thread), viewModel.state.value)
            assertEquals(listOf("thread 2"), session.timelines.calls)
        }

    @Test
    fun `does not add a reply it already shows`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            session.timelines.thread = { CompletableDeferred<Outcome<PostThread>>().await() }
            publish(ownReply)
            publish(ownReply)
            assertEquals(listOf(reply, ownReply), viewModel.shown().descendants)
            assertEquals(listOf("thread 2", "thread 2"), session.timelines.calls)
        }

    @Test
    fun `ignores a published post before the thread loaded`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Outcome<PostThread>>()
            session.timelines.thread = { gate.await() }
            val viewModel = newViewModel()
            runCurrent()
            publish(ownReply)
            gate.complete(Outcome.Success(thread))
            runCurrent()
            assertEquals(ThreadUiState.Loaded(thread), viewModel.state.value)
            assertEquals(listOf("thread 2"), session.timelines.calls)
        }
}
