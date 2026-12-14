package zone.thewired.droid.feature.timeline

import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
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
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock

/** Which timelines are read through the saved copy, and what the view model tells it to forget. */
@OptIn(ExperimentalCoroutinesApi::class)
class TimelineViewModelCacheTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val posts = listOf(TimelineFixtures.post("1"), TimelineFixtures.post("2"))
    private val stream = MutableSharedFlow<StreamEvent>()
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)
    private val cache = TimelineFixtures.RecordingTimelineCache()

    /** What the cache is asked when the home timeline is read through it. */
    private val homePages = "pages ${key.storageKey} home"

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.timelines.timeline = { _, _ -> Outcome.Success(Page(posts, null, null)) }
        session.streaming.events = { stream }
    }

    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    private fun newViewModel(
        kind: TimelineKind = TimelineKind.Home,
        account: String = key.storageKey,
    ): TimelineViewModel {
        val sessions = SessionProvider { session }
        val store =
            PostStore(
                sessions = sessions,
                scope = hubScope,
                log = diagnostics.log,
                streamEvents = { StreamHub(sessions = sessions, scope = hubScope).events(it) },
            )
        return TimelineViewModel(
            account = account,
            initialKind = kind,
            sessions = sessions,
            sources =
                TimelineSources(
                    hub = StreamHub(sessions = sessions, scope = hubScope),
                    cache = cache,
                    anchors = TimelineFixtures.RecordingTimelineAnchors(),
                    markers = TimelineFixtures.markerSync(sessions, hubScope, diagnostics.log),
                    connected = ConnectedPreferencesRepository(sessions = sessions, log = diagnostics.log),
                    defaults = TimelineFixtures.FakeDefaultTimelines(),
                    clock = Clock.System,
                    device = DeviceFixtures.feed(diagnostics.log),
                    seen = DeviceFixtures.seenPosts(diagnostics.log),
                ),
            store = store,
            signals = RefreshSignals(diagnostics.log),
            log = diagnostics.log,
        )
    }

    @Test
    fun `reads the home timeline through the cache`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(posts, viewModel.posts.asSnapshot())
            assertTrue(homePages in cache.calls)
            assertTrue(diagnostics.log.entries.any { it.message == "home timeline read through the cache" })
        }

    @Test
    fun `reads other timelines straight from the server`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(kind = TimelineKind.Local)
            assertEquals(posts, viewModel.posts.asSnapshot())
            assertEquals(emptyList(), cache.calls)
        }

    @Test
    fun `switching to home reads it through the cache`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(kind = TimelineKind.Local)
            viewModel.posts.asSnapshot()
            viewModel.selectKind(TimelineKind.Home)
            runCurrent()
            viewModel.posts.asSnapshot()
            assertTrue(homePages in cache.calls)
        }

    @Test
    fun `without an account key the home timeline is not saved`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(account = "garbage")
            viewModel.posts.first()
            runCurrent()
            assertEquals(emptyList(), cache.calls)
        }

    @Test
    fun `forgets a deleted post in the saved timeline`() =
        runTest(dispatcher) {
            newViewModel().run { runCurrent() }
            stream.emit(StreamEvent.PostDeleted("7"))
            runCurrent()
            stream.emit(StreamEvent.PostDeleted("8"))
            runCurrent()
            assertEquals(listOf("forget ${key.storageKey} 7", "forget ${key.storageKey} 8"), cache.calls)
        }

    @Test
    fun `forgets each post once and ends with the deletions`() =
        runTest(dispatcher) {
            cache.forgetDeleted(account = key, deleted = flowOf(setOf("7"), setOf("7", "8")), debug = {})
            assertEquals(listOf("forget ${key.storageKey} 7", "forget ${key.storageKey} 8"), cache.calls)
        }

    @Test
    fun `forgets nothing without an account key`() =
        runTest(dispatcher) {
            newViewModel(account = "garbage").run { runCurrent() }
            stream.emit(StreamEvent.PostDeleted("7"))
            runCurrent()
            assertEquals(emptyList(), cache.calls)
        }
}
