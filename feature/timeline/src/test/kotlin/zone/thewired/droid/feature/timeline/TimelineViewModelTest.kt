package zone.thewired.droid.feature.timeline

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
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.interactions.PostChange
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.post.PostNavigationEvent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class TimelineViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val first = SampleData.post("1")
    private val second = SampleData.post("2")
    private val stream = MutableSharedFlow<StreamEvent>()
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.timelines.timeline = { _, _ -> page(first, second) }
        session.streaming.events = { stream }
    }

    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    private fun page(vararg posts: Post): Outcome<Page<Post>> = Outcome.Success(Page(posts.toList(), null, null))

    private fun newViewModel(
        kind: TimelineKind = TimelineKind.Home,
        sessions: SessionProvider = SessionProvider { session },
        account: String = key.storageKey,
        log: LogSink = diagnostics.log,
        store: PostStore = PostStore(sessions = sessions, scope = hubScope, log = log),
    ) = TimelineViewModel(
        account = account,
        initialKind = kind,
        sessions = sessions,
        sources =
            TimelineSources(
                hub = StreamHub(sessions = sessions, scope = hubScope),
                cache = TimelineFixtures.RecordingTimelineCache(),
                anchors = TimelineFixtures.RecordingTimelineAnchors(),
                markers = TimelineFixtures.markerSync(sessions, hubScope, log),
                connected = ConnectedPreferencesRepository(sessions = sessions, log = log),
                defaults = TimelineFixtures.FakeDefaultTimelines(),
                clock = Clock.System,
                device = DeviceFixtures.feed(log),
                seen = DeviceFixtures.seenPosts(log),
            ),
        store = store,
        signals = RefreshSignals(log),
        log = log,
    )

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: TimelineViewModel): List<PostNavigationEvent> {
        val events = mutableListOf<PostNavigationEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    @Test
    fun `loads the first page of the home timeline`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(listOf(first, second), viewModel.posts.asSnapshot())
            assertEquals(listOf("timeline Home null"), session.timelines.calls)
            assertEquals(TimelineKind.Home, viewModel.state.value.kind)
        }

    @Test
    fun `the state starts with the initial kind, no new posts and no scrobbles`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(kind = TimelineKind.Local)
            assertEquals(TimelineUiState(kind = TimelineKind.Local), viewModel.state.value)
        }

    @Test
    fun `knows whether the server keeps listens`() =
        runTest(dispatcher) {
            val listening = FakeAccountSession(account = key, capabilities = Capabilities(setOf(Capability.Scrobbles)))
            val kept = newViewModel(sessions = SessionProvider { listening })
            val without = newViewModel()
            val signedOut = newViewModel(sessions = SessionProvider { null })
            runCurrent()
            assertTrue(kept.state.value.isScrobbleAvailable)
            assertFalse(without.state.value.isScrobbleAvailable)
            assertFalse(signedOut.state.value.isScrobbleAvailable)
        }

    @Test
    fun `reloads with the new kind when another one is selected`() =
        runTest(dispatcher) {
            session.timelines.timeline = { kind, _ -> if (kind == TimelineKind.Local) page(second) else page(first) }
            val viewModel = newViewModel()
            assertEquals(listOf(first), viewModel.posts.asSnapshot())
            viewModel.selectKind(TimelineKind.Local)
            runCurrent()
            assertEquals(TimelineKind.Local, viewModel.state.value.kind)
            assertEquals(listOf(second), viewModel.posts.asSnapshot())
            assertEquals(listOf("timeline Home null", "timeline Local null"), session.timelines.calls)
        }

    @Test
    fun `switching kind loads the new kind once`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.posts.asSnapshot()
            viewModel.selectKind(TimelineKind.Local)
            runCurrent()
            viewModel.selectKind(TimelineKind.Local)
            runCurrent()
            viewModel.posts.asSnapshot()
            assertEquals(1, session.timelines.calls.count { it == "timeline Local null" })
        }

    @Test
    fun `switches between home, local and federated only`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.selectKind(TimelineKind.Federated)
            assertEquals(TimelineKind.Federated, viewModel.state.value.kind)
            viewModel.selectKind(TimelineKind.Bookmarks)
            viewModel.selectKind(TimelineKind.Hashtag("wired"))
            assertEquals(TimelineKind.Federated, viewModel.state.value.kind)
        }

    @Test
    fun `keeps a hashtag timeline fixed`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(kind = TimelineKind.Hashtag("wired"))
            viewModel.selectKind(TimelineKind.Home)
            assertEquals(TimelineKind.Hashtag("wired"), viewModel.state.value.kind)
            assertEquals(listOf(first, second), viewModel.posts.asSnapshot())
            assertEquals(listOf("timeline Hashtag(name=wired) null"), session.timelines.calls)
        }

    /** The error the first load of [viewModel]'s posts ended with. */
    private suspend fun loadError(viewModel: TimelineViewModel): Throwable? {
        var failure: Throwable? = null
        val handler =
            LoadErrorHandler { combinedLoadStates ->
                failure = (combinedLoadStates.refresh as? LoadState.Error)?.error
                ErrorRecovery.RETURN_CURRENT_SNAPSHOT
            }
        viewModel.posts.asSnapshot(handler)
        return failure
    }

    @Test
    fun `fails the load as unauthorized when the account has no session`() =
        runTest(dispatcher) {
            val failure = loadError(newViewModel(sessions = SessionProvider { null }))
            assertEquals(SessionError.Unauthorized, assertIs<SessionErrorException>(failure).error)
            assertEquals(emptyList(), session.timelines.calls)
        }

    @Test
    fun `leaves breadcrumbs for a page and a failure`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            session.timelines.timeline = { kind, _ ->
                if (kind == TimelineKind.Local) Outcome.Failure(SessionError.NotFound) else page(first, second)
            }
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            viewModel.posts.asSnapshot()
            viewModel.selectKind(TimelineKind.Local)
            runCurrent()
            assertIs<SessionErrorException>(loadError(viewModel))
            assertEquals(true, lines.any { it.startsWith("page requested (") })
            assertEquals(true, lines.any { it.startsWith("page arrived: 2 posts, next cursor absent") })
            assertEquals(true, lines.any { it.startsWith("page failed:") })
            assertEquals(true, lines.any { it.startsWith("timeline switched to ") })
        }

    @Test
    fun `leaves a breadcrumb when the account has no session`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel =
                newViewModel(
                    sessions = SessionProvider { null },
                    log =
                        LogSink { _, _, message ->
                            lines +=
                                message
                        },
                )
            assertIs<SessionErrorException>(loadError(viewModel))
            assertEquals(true, lines.contains("no session for the account"))
        }

    @Test
    fun `leaves a breadcrumb when a vote fails`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            session.publishing.vote = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            viewModel.onPostAction(first, PostAction.Vote(choices = listOf(0)))
            runCurrent()
            assertEquals(true, lines.any { it.startsWith("vote failed:") })
        }

    @Test
    fun `fails the load as unauthorized when the account key is malformed`() =
        runTest(dispatcher) {
            val failure = loadError(newViewModel(account = "garbage"))
            assertEquals(SessionError.Unauthorized, assertIs<SessionErrorException>(failure).error)
        }

    @Test
    fun `shows a favourite at once through the overrides`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, favourite ->
                Outcome.Success(first.copy(isFavourited = favourite, favouritesCount = 9))
            }
            val viewModel = newViewModel()
            viewModel.posts.asSnapshot()
            viewModel.onPostAction(first, PostAction.ToggleFavourite)
            runCurrent()
            val shown = viewModel.posts.asSnapshot()
            assertEquals(listOf(true, false), shown.map { it.isFavourited })
            assertEquals(9, shown.first().favouritesCount)
            assertEquals(listOf("setFavourite 1 true"), session.interactions.calls)
        }

    @Test
    fun `reports a failed toggle and puts the post back`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first, PostAction.ToggleFavourite)
            runCurrent()
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.NotFound)), events)
            assertEquals(
                false,
                viewModel.posts
                    .asSnapshot()
                    .first()
                    .isFavourited,
            )
        }

    @Test
    fun `a fresh page replaces a settled change`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, favourite ->
                Outcome.Success(first.copy(isFavourited = favourite, favouritesCount = 9))
            }
            val store =
                PostStore(sessions = SessionProvider { session }, scope = hubScope, log = diagnostics.log)
            val viewModel = newViewModel(store = store)
            runCurrent()
            viewModel.onPostAction(first, PostAction.ToggleFavourite)
            runCurrent()
            assertEquals(9, store.apply(account = key, post = first).favouritesCount)
            session.timelines.timeline = { _, _ -> page(first.copy(favouritesCount = 42), second) }
            val reopened = newViewModel(store = store)
            assertEquals(
                42,
                reopened.posts
                    .asSnapshot()
                    .first()
                    .favouritesCount,
            )
        }

    @Test
    fun `shows a change made on another screen`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, favourite ->
                Outcome.Success(first.copy(isFavourited = favourite))
            }
            val store =
                PostStore(sessions = SessionProvider { session }, scope = hubScope, log = diagnostics.log)
            val viewModel = newViewModel(store = store)
            assertFalse(
                viewModel.posts
                    .asSnapshot()
                    .first()
                    .isFavourited,
            )
            val change = store.toggleFavourite(key, first)
            assertEquals(PostChange.Applied(first.copy(isFavourited = true)), change)
            runCurrent()
            assertTrue(
                viewModel.posts
                    .asSnapshot()
                    .first()
                    .isFavourited,
            )
        }

    @Test
    fun `turns navigation actions into events`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first, PostAction.OpenThread)
            viewModel.onPostAction(first, PostAction.OpenAuthor(first.author))
            viewModel.onPostAction(second, PostAction.Reply)
            viewModel.onPostAction(second, PostAction.Quote)
            viewModel.onPostAction(second, PostAction.OpenMedia(index = 1))
            runCurrent()
            assertEquals(
                listOf(
                    PostNavigationEvent.OpenThread("1"),
                    PostNavigationEvent.OpenProfile(first.author.id),
                    PostNavigationEvent.Reply("2"),
                    PostNavigationEvent.Quote("2"),
                    PostNavigationEvent.OpenMedia("2", 1),
                ),
                events,
            )
        }

    @Test
    fun `counts the new posts of the home timeline`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(0, viewModel.state.value.newCount)
            stream.emit(StreamEvent.NewPost(TimelineKind.Home, first))
            stream.emit(StreamEvent.NewPost(TimelineKind.Local, first))
            stream.emit(StreamEvent.NewPost(TimelineKind.Home, second))
            runCurrent()
            assertEquals(2, viewModel.state.value.newCount)
        }

    @Test
    fun `resets the count and asks for a refresh when the new posts are shown`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val refreshes = mutableListOf<Unit>()
            backgroundScope.launch { viewModel.refreshRequests.collect { refreshes += it } }
            runCurrent()
            stream.emit(StreamEvent.NewPost(TimelineKind.Home, first))
            runCurrent()
            viewModel.showNew()
            runCurrent()
            assertEquals(0, viewModel.state.value.newCount)
            assertEquals(1, refreshes.size)
        }

    @Test
    fun `hides a deleted post`() =
        runTest(dispatcher) {
            val sessions = SessionProvider { session }
            val store =
                PostStore(
                    sessions = sessions,
                    scope = hubScope,
                    log = diagnostics.log,
                    streamEvents = { StreamHub(sessions = sessions, scope = hubScope).events(it) },
                )
            val viewModel = newViewModel(store = store)
            runCurrent()
            assertEquals(listOf(first, second), viewModel.posts.asSnapshot())
            stream.emit(StreamEvent.PostDeleted("1"))
            runCurrent()
            assertEquals(listOf(second), viewModel.posts.asSnapshot())
        }

    @Test
    fun `hides a post deleted on another screen`() =
        runTest(dispatcher) {
            val store =
                PostStore(sessions = SessionProvider { session }, scope = hubScope, log = diagnostics.log)
            val viewModel = newViewModel(store = store)
            assertEquals(listOf(first, second), viewModel.posts.asSnapshot())
            store.markDeleted(key, "1")
            runCurrent()
            assertEquals(listOf(second), viewModel.posts.asSnapshot())
        }

    @Test
    fun `listens for live updates only while the home timeline is shown`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(kind = TimelineKind.Local)
            runCurrent()
            assertEquals(emptyList(), session.streaming.calls)
            viewModel.selectKind(TimelineKind.Home)
            runCurrent()
            assertEquals(1, stream.subscriptionCount.value)
            viewModel.selectKind(TimelineKind.Federated)
            runCurrent()
            assertEquals(1, session.streaming.calls.size)
        }

    @Test
    fun `forgets the count when another timeline is selected but not when the same one is`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            stream.emit(StreamEvent.NewPost(TimelineKind.Home, first))
            runCurrent()
            viewModel.selectKind(TimelineKind.Home)
            assertEquals(1, viewModel.state.value.newCount)
            viewModel.selectKind(TimelineKind.Local)
            assertEquals(0, viewModel.state.value.newCount)
        }

    @Test
    fun `selecting the shown kind again keeps the new count`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            runCurrent()
            stream.emit(StreamEvent.NewPost(TimelineKind.Home, first))
            stream.emit(StreamEvent.NewPost(TimelineKind.Home, second))
            runCurrent()
            viewModel.selectKind(TimelineKind.Home)
            assertEquals(2, viewModel.state.value.newCount)
            assertFalse(lines.any { it.startsWith("timeline switched to ") })
        }

    @Test
    fun `does not listen for live updates without a valid account`() =
        runTest(dispatcher) {
            newViewModel(account = "garbage").run { runCurrent() }
            assertEquals(emptyList(), session.streaming.calls)
        }
}
