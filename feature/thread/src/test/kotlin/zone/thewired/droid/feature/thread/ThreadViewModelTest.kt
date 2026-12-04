package zone.thewired.droid.feature.thread

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostChange
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.refresh.RefreshSignal
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.post.PostNavigationEvent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class ThreadViewModelTest {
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

    private fun TestScope.newViewModel(
        sessions: SessionProvider = SessionProvider { session },
        account: String = key.storageKey,
        log: LogSink = diagnostics.log,
        store: PostStore = PostStore(sessions = sessions, scope = backgroundScope, log = log),
    ) = ThreadViewModel(
        account = account,
        postId = "2",
        sessions = sessions,
        store = store,
        signals = signals,
        log = log,
    )

    /** Publishes [post] as [account] and lets the view model act on it. */
    private fun TestScope.publish(
        post: Post,
        account: AccountKey = key,
    ) {
        signals.emit(RefreshSignal.PostPublished(account = account, post = post))
        runCurrent()
    }

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: ThreadViewModel): List<PostNavigationEvent> {
        val events = mutableListOf<PostNavigationEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** The thread the view model shows, which must be loaded. */
    private fun ThreadViewModel.shown(): PostThread = assertIs<ThreadUiState.Loaded>(state.value).thread

    /** Every post of the thread the view model shows, in reading order. */
    private fun ThreadViewModel.shownPosts(): List<Post> = shown().let { it.ancestors + it.focus + it.descendants }

    /** The post [id] of the thread the view model shows. */
    private fun ThreadViewModel.shownPost(id: String): Post = shownPosts().first { it.id == id }

    @Test
    fun `loads the thread when it is created`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(ThreadUiState.Loading, viewModel.state.value)
            runCurrent()
            assertEquals(ThreadUiState.Loaded(thread), viewModel.state.value)
            assertEquals(listOf("thread 2"), session.timelines.calls)
        }

    @Test
    fun `leaves breadcrumbs for a load and a failure`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val sink = LogSink { _, _, message -> lines += message }
            val viewModel = newViewModel(log = sink)
            runCurrent()
            session.timelines.thread = { Outcome.Failure(SessionError.NotFound) }
            viewModel.retry()
            runCurrent()
            assertEquals(
                listOf(
                    "load requested (2)",
                    "thread arrived: 3 posts",
                    "load requested (2)",
                    "load failed: ${SessionError.NotFound}",
                ),
                lines,
            )
        }

    @Test
    fun `fails with the error the server answered`() =
        runTest(dispatcher) {
            session.timelines.thread = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(ThreadUiState.Failed(SessionError.NotFound), viewModel.state.value)
        }

    @Test
    fun `fails as unauthorized when the account has no session`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            runCurrent()
            assertEquals(ThreadUiState.Failed(SessionError.Unauthorized), viewModel.state.value)
            assertEquals(emptyList(), session.timelines.calls)
        }

    @Test
    fun `fails as unauthorized when the account key is malformed`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(account = "garbage")
            runCurrent()
            assertEquals(ThreadUiState.Failed(SessionError.Unauthorized), viewModel.state.value)
        }

    @Test
    fun `loads again after a failure when asked to retry`() =
        runTest(dispatcher) {
            session.timelines.thread = { Outcome.Failure(SessionError.Network(detail = "offline")) }
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(ThreadUiState.Failed(SessionError.Network(detail = "offline")), viewModel.state.value)
            session.timelines.thread = { Outcome.Success(thread) }
            viewModel.retry()
            runCurrent()
            assertEquals(ThreadUiState.Loaded(thread), viewModel.state.value)
            assertEquals(listOf("thread 2", "thread 2"), session.timelines.calls)
        }

    @Test
    fun `shows the loading state again while a retry is under way`() =
        runTest(dispatcher) {
            session.timelines.thread = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            runCurrent()
            val gate = CompletableDeferred<Outcome<PostThread>>()
            session.timelines.thread = { gate.await() }
            viewModel.retry()
            runCurrent()
            assertEquals(ThreadUiState.Loading, viewModel.state.value)
            gate.complete(Outcome.Success(thread))
            runCurrent()
            assertEquals(ThreadUiState.Loaded(thread), viewModel.state.value)
        }

    @Test
    fun `ignores a retry while the thread is loading`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Outcome<PostThread>>()
            session.timelines.thread = { gate.await() }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.retry()
            runCurrent()
            assertEquals(listOf("thread 2"), session.timelines.calls)
            gate.complete(Outcome.Success(thread))
            runCurrent()
            assertEquals(ThreadUiState.Loaded(thread), viewModel.state.value)
        }

    @Test
    fun `shows a favourite at once on every part of the thread`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { id, favourite ->
                Outcome.Success(listOf(ancestor, focus, reply).first { it.id == id }.copy(isFavourited = favourite))
            }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onPostAction(ancestor, PostAction.ToggleFavourite)
            viewModel.onPostAction(focus, PostAction.ToggleFavourite)
            viewModel.onPostAction(reply, PostAction.ToggleFavourite)
            runCurrent()
            assertEquals(listOf(true, true, true), viewModel.shownPosts().map { it.isFavourited })
            assertEquals(
                listOf("setFavourite 1 true", "setFavourite 2 true", "setFavourite 3 true"),
                session.interactions.calls,
            )
        }

    @Test
    fun `shows a change made on another screen`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, favourite ->
                Outcome.Success(focus.copy(isFavourited = favourite))
            }
            val store =
                PostStore(sessions = SessionProvider { session }, scope = backgroundScope, log = diagnostics.log)
            val viewModel = newViewModel(store = store)
            runCurrent()
            val change = store.toggleFavourite(key, focus)
            assertEquals(PostChange.Applied(focus.copy(isFavourited = true)), change)
            runCurrent()
            assertEquals(true, viewModel.shownPost("2").isFavourited)
        }

    /** The view model of a loaded thread, after the post [id] was deleted from the store it shares. */
    private fun TestScope.viewModelAfterDeleting(id: String): ThreadViewModel {
        val store =
            PostStore(sessions = SessionProvider { session }, scope = backgroundScope, log = diagnostics.log)
        val viewModel = newViewModel(store = store)
        runCurrent()
        store.markDeleted(key, id)
        runCurrent()
        return viewModel
    }

    @Test
    fun `leaves out a deleted reply`() =
        runTest(dispatcher) {
            val viewModel = viewModelAfterDeleting("3")
            assertEquals(listOf("1", "2"), viewModel.shownPosts().map { it.id })
        }

    @Test
    fun `leaves out a deleted ancestor`() =
        runTest(dispatcher) {
            val viewModel = viewModelAfterDeleting("1")
            assertEquals(listOf("2", "3"), viewModel.shownPosts().map { it.id })
        }

    @Test
    fun `shows the thread as not found when its post is deleted`() =
        runTest(dispatcher) {
            val viewModel = viewModelAfterDeleting("2")
            assertEquals(ThreadUiState.Failed(SessionError.NotFound), viewModel.state.value)
        }

    @Test
    fun `a fresh load replaces a settled change`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, favourite ->
                Outcome.Success(focus.copy(isFavourited = favourite, favouritesCount = 1))
            }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onPostAction(focus, PostAction.ToggleFavourite)
            runCurrent()
            assertEquals(1, viewModel.shownPost("2").favouritesCount)
            session.timelines.thread = { Outcome.Success(thread.copy(focus = focus.copy(favouritesCount = 42))) }
            viewModel.retry()
            runCurrent()
            assertEquals(42, viewModel.shownPost("2").favouritesCount)
        }

    @Test
    fun `reports a failed toggle and puts the post back`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(focus, PostAction.ToggleFavourite)
            runCurrent()
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.NotFound)), events)
            assertEquals(false, viewModel.shownPost("2").isFavourited)
        }

    @Test
    fun `turns navigation actions into events`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(ancestor, PostAction.OpenThread)
            viewModel.onPostAction(focus, PostAction.OpenAuthor(focus.author))
            viewModel.onPostAction(reply, PostAction.Reply)
            viewModel.onPostAction(reply, PostAction.Quote)
            viewModel.onPostAction(reply, PostAction.OpenMedia(index = 1))
            runCurrent()
            assertEquals(
                listOf(
                    PostNavigationEvent.OpenThread("1"),
                    PostNavigationEvent.OpenProfile(focus.author.id),
                    PostNavigationEvent.Reply("3"),
                    PostNavigationEvent.Quote("3"),
                    PostNavigationEvent.OpenMedia("3", 1),
                ),
                events,
            )
        }

    @Test
    fun `refreshing keeps the thread and then shows the new copy`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            val newer = thread.copy(descendants = thread.descendants + SampleData.post("4").copy(replyToId = "2"))
            val gate = CompletableDeferred<Outcome<PostThread>>()
            session.timelines.thread = { gate.await() }
            viewModel.refresh()
            runCurrent()
            viewModel.refresh()
            runCurrent()
            assertEquals(ThreadUiState.Loaded(thread, isRefreshing = true), viewModel.state.value)
            assertEquals(listOf("thread 2", "thread 2"), session.timelines.calls)
            gate.complete(Outcome.Success(newer))
            runCurrent()
            assertEquals(ThreadUiState.Loaded(newer), viewModel.state.value)
        }

    @Test
    fun `a failed refresh keeps the thread and says why`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel = newViewModel(log = { _, _, message -> lines += message })
            runCurrent()
            val error = SessionError.Network(detail = "down")
            session.timelines.thread = { Outcome.Failure(error) }
            viewModel.refresh()
            runCurrent()
            assertEquals(ThreadUiState.Loaded(thread, refreshError = error), viewModel.state.value)
            assertEquals(
                listOf("refresh requested (2)", "refresh failed: $error"),
                lines.takeLast(2),
            )
        }

    @Test
    fun `refreshing a failed thread loads it again`() =
        runTest(dispatcher) {
            session.timelines.thread = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            runCurrent()
            val gate = CompletableDeferred<Outcome<PostThread>>()
            session.timelines.thread = { gate.await() }
            viewModel.refresh()
            runCurrent()
            assertEquals(ThreadUiState.Loading, viewModel.state.value)
            gate.complete(Outcome.Success(thread))
            runCurrent()
            assertEquals(ThreadUiState.Loaded(thread), viewModel.state.value)
            assertEquals(listOf("thread 2", "thread 2"), session.timelines.calls)
        }

    @Test
    fun `refreshing while loading does nothing`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Outcome<PostThread>>()
            session.timelines.thread = { gate.await() }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.refresh()
            runCurrent()
            assertEquals(listOf("thread 2"), session.timelines.calls)
            gate.complete(Outcome.Success(thread))
            runCurrent()
            assertEquals(ThreadUiState.Loaded(thread), viewModel.state.value)
        }

    @Test
    fun `the overlay keeps the refresh flags`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, favourite ->
                Outcome.Success(focus.copy(isFavourited = favourite))
            }
            val viewModel = newViewModel()
            runCurrent()
            session.timelines.thread = { CompletableDeferred<Outcome<PostThread>>().await() }
            viewModel.refresh()
            runCurrent()
            viewModel.onPostAction(focus, PostAction.ToggleFavourite)
            runCurrent()
            val shown = assertIs<ThreadUiState.Loaded>(viewModel.state.value)
            assertEquals(true, shown.isRefreshing)
            assertEquals(true, shown.thread.focus.isFavourited)
        }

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
