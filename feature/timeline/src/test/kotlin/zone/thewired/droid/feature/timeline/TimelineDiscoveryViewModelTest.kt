package zone.thewired.droid.feature.timeline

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
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostMenuAction
import zone.thewired.droid.core.ui.post.PostNavigationEvent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class TimelineDiscoveryViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val first = SampleData.post("1")
    private val second = SampleData.post("2")
    private val stream = MutableSharedFlow<StreamEvent>()
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)
    private val connected = Capabilities(setOf(Capability.ConnectedTimeline))
    private val keepSnapshot = LoadErrorHandler { ErrorRecovery.RETURN_CURRENT_SNAPSHOT }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    private fun page(vararg posts: Post): Outcome<Page<Post>> = Outcome.Success(Page(posts.toList(), null, null))

    private fun newSession(capabilities: Capabilities): FakeAccountSession {
        val session = FakeAccountSession(account = key, capabilities = capabilities)
        session.timelines.timeline = { _, _ -> page(first, second) }
        session.streaming.events = { stream }
        return session
    }

    private fun newViewModel(
        kind: TimelineKind = TimelineKind.Home,
        capabilities: Capabilities = Capabilities.NONE,
        session: FakeAccountSession = newSession(capabilities),
        sessions: SessionProvider = SessionProvider { session },
    ) = TimelineViewModel(
        account = key.storageKey,
        initialKind = kind,
        sessions = sessions,
        sources =
            TimelineSources(
                hub = StreamHub(sessions = sessions, scope = hubScope),
                cache = TimelineFixtures.RecordingTimelineCache(),
                anchors = TimelineFixtures.RecordingTimelineAnchors(),
                markers = TimelineFixtures.markerSync(sessions, hubScope, diagnostics.log),
                connected = ConnectedPreferencesRepository(sessions = sessions, log = diagnostics.log),
                defaults = TimelineFixtures.FakeDefaultTimelines(),
                clock = Clock.System,
                device = DeviceFixtures.feed(diagnostics.log),
                seen = DeviceFixtures.seenPosts(diagnostics.log),
            ),
        store = PostStore(sessions = sessions, scope = hubScope, log = diagnostics.log),
        signals = RefreshSignals(diagnostics.log),
        log = diagnostics.log,
    )

    /** Collects the view model's refresh requests as a screen would; the list grows as they arrive. */
    private fun TestScope.collectRefreshRequests(viewModel: TimelineViewModel): List<Unit> {
        val requests = mutableListOf<Unit>()
        backgroundScope.launch { viewModel.refreshRequests.collect { requests += it } }
        runCurrent()
        return requests
    }

    /**
     * Loads the posts of [viewModel] to the end of the list, retrying a page that fails: paging-testing cannot
     * return the current snapshot once a later page has failed under a scroll.
     */
    private suspend fun scrollToEnd(viewModel: TimelineViewModel): List<Post> =
        viewModel.posts.asSnapshot(onError = LoadErrorHandler { ErrorRecovery.RETRY }) {
            appendScrollWhile { true }
        }

    /** A Connected timeline of one post whose next page fails with [error] once, then is the empty end. */
    private fun sessionFailingLater(error: SessionError): FakeAccountSession {
        val session = newSession(connected)
        var hasFailed = false
        session.timelines.timeline = { _, cursor ->
            when {
                cursor == null -> {
                    Outcome.Success(Page(listOf(first), Cursor("page=abc&offset=20&limit=20"), null))
                }

                hasFailed -> {
                    page()
                }

                else -> {
                    hasFailed = true
                    Outcome.Failure(error)
                }
            }
        }
        return session
    }

    private fun messages(): List<String> = diagnostics.log.entries.map { it.message }

    @Test
    fun `offers the discovery timeline the server has`() =
        runTest(dispatcher) {
            val ranked = newViewModel(capabilities = connected)
            val trending = newViewModel(capabilities = Capabilities(setOf(Capability.TrendingPosts)))
            val neither = newViewModel()
            val signedOut = newViewModel(sessions = SessionProvider { null })
            runCurrent()
            assertEquals(TimelineKind.Connected, ranked.state.value.discovery)
            assertEquals(TimelineKind.Trending, trending.state.value.discovery)
            assertNull(neither.state.value.discovery)
            assertNull(signedOut.state.value.discovery)
        }

    @Test
    fun `a saved discovery timeline the server lacks gives way to home`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(kind = TimelineKind.Connected)
            runCurrent()
            assertEquals(TimelineKind.Home, viewModel.state.value.kind)
            assertContains(messages(), "Connected not offered here, showing Home")
        }

    @Test
    fun `keeps a saved discovery timeline the server offers`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(kind = TimelineKind.Connected, capabilities = connected)
            runCurrent()
            assertEquals(TimelineKind.Connected, viewModel.state.value.kind)
        }

    @Test
    fun `switches from home to connected and back`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(capabilities = connected)
            runCurrent()
            viewModel.selectKind(TimelineKind.Connected)
            assertEquals(TimelineKind.Connected, viewModel.state.value.kind)
            viewModel.selectKind(TimelineKind.Home)
            assertEquals(TimelineKind.Home, viewModel.state.value.kind)
        }

    @Test
    fun `loads from the top again when a later page's snapshot expired`() =
        runTest(dispatcher) {
            val session = sessionFailingLater(SessionError.Server(410, "snapshot expired"))
            val viewModel = newViewModel(kind = TimelineKind.Connected, session = session)
            val requests = collectRefreshRequests(viewModel)
            val shown = scrollToEnd(viewModel)
            runCurrent()
            assertEquals(listOf(first), shown)
            assertEquals(listOf(Unit), requests)
            assertContains(messages(), "paging snapshot expired, loading from the top")
        }

    @Test
    fun `an expired first page asks for nothing`() =
        runTest(dispatcher) {
            val session = newSession(connected)
            session.timelines.timeline = { _, _ -> Outcome.Failure(SessionError.Server(410, "snapshot expired")) }
            val viewModel = newViewModel(kind = TimelineKind.Connected, session = session)
            val requests = collectRefreshRequests(viewModel)
            val shown = viewModel.posts.asSnapshot(onError = keepSnapshot)
            runCurrent()
            assertEquals(emptyList(), shown)
            assertEquals(emptyList(), requests)
        }

    @Test
    fun `other failures of a later page ask for nothing`() =
        runTest(dispatcher) {
            val session = sessionFailingLater(SessionError.NotFound)
            val viewModel = newViewModel(kind = TimelineKind.Connected, session = session)
            val requests = collectRefreshRequests(viewModel)
            val shown = scrollToEnd(viewModel)
            runCurrent()
            assertEquals(listOf(first), shown)
            assertEquals(emptyList(), requests)
        }

    @Test
    fun `hides a post the reader sees less of until the timeline changes`() =
        runTest(dispatcher) {
            val session = newSession(connected)
            session.discovery.showLess = { Outcome.Success(Unit) }
            val viewModel = newViewModel(kind = TimelineKind.Connected, session = session)
            viewModel.onPostAction(first, PostMenuAction.ShowLess)
            runCurrent()
            assertEquals(listOf(second), viewModel.posts.asSnapshot())
            viewModel.selectKind(TimelineKind.Home)
            runCurrent()
            assertEquals(listOf(first, second), viewModel.posts.asSnapshot())
        }

    /** A Connected session whose reader follows no tags, with two trending and [followed] answering a follow. */
    private fun sessionWithoutTags(followed: Outcome<Unit> = Outcome.Success(Unit)): FakeAccountSession {
        val session = newSession(connected)
        session.discovery.followedTags = { Outcome.Success(emptyList()) }
        session.discovery.trendingTags = { Outcome.Success(listOf("lain", "frieren")) }
        session.discovery.followTag = { followed }
        return session
    }

    @Test
    fun `offers interests on connected and loads again after following`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(kind = TimelineKind.Connected, session = sessionWithoutTags())
            val requests = collectRefreshRequests(viewModel)
            assertEquals(
                listOf("lain", "frieren"),
                viewModel.state.value.interests
                    ?.tags,
            )
            viewModel.toggleInterest("lain")
            viewModel.followInterests()
            runCurrent()
            assertEquals(listOf(Unit), requests)
            assertNull(viewModel.state.value.interests)
        }

    @Test
    fun `a failed follow shows the error`() =
        runTest(dispatcher) {
            val session = sessionWithoutTags(followed = Outcome.Failure(SessionError.Forbidden))
            val viewModel = newViewModel(kind = TimelineKind.Connected, session = session)
            val events = mutableListOf<PostNavigationEvent>()
            backgroundScope.launch { viewModel.events.collect { events += it } }
            runCurrent()
            viewModel.toggleInterest("lain")
            viewModel.followInterests()
            runCurrent()
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.Forbidden)), events)
        }

    @Test
    fun `skipping hides the interests`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(kind = TimelineKind.Connected, session = sessionWithoutTags())
            runCurrent()
            viewModel.skipInterests()
            assertNull(viewModel.state.value.interests)
        }

    @Test
    fun `home offers no interests`() =
        runTest(dispatcher) {
            val session = sessionWithoutTags()
            val viewModel = newViewModel(session = session)
            runCurrent()
            assertFalse("followedTags" in session.discovery.calls)
            assertNull(viewModel.state.value.interests)
        }
}
