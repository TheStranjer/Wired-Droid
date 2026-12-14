package zone.thewired.droid.feature.timeline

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
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.refresh.RefreshSignal
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/** When the timeline asks to be loaded again by itself, and when it forgets the count of new posts. */
@OptIn(ExperimentalCoroutinesApi::class)
class TimelineViewModelRefreshTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val first = SampleData.post("1")
    private val stream = MutableSharedFlow<StreamEvent>()
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)
    private val signals = RefreshSignals(diagnostics.log)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.streaming.events = { stream }
    }

    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    private fun newViewModel(log: LogSink = diagnostics.log): TimelineViewModel {
        val sessions = SessionProvider { session }
        return TimelineViewModel(
            account = key.storageKey,
            initialKind = TimelineKind.Home,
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
            store = PostStore(sessions = sessions, scope = hubScope, log = log),
            signals = signals,
            log = log,
        )
    }

    /** Collects the view model's automatic refreshes as a screen would; the list grows as they arrive. */
    private fun TestScope.collectAutoRefreshes(viewModel: TimelineViewModel): List<Unit> {
        val refreshes = mutableListOf<Unit>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.autoRefreshes.collect { refreshes += it }
        }
        runCurrent()
        return refreshes
    }

    @Test
    fun `asks for a refresh when the app comes back`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val refreshes = collectAutoRefreshes(newViewModel(log = LogSink { _, _, message -> lines += message }))
            signals.emit(RefreshSignal.Resumed(awayFor = 3.minutes))
            runCurrent()
            assertEquals(1, refreshes.size)
            assertEquals(1, lines.count { it == "auto refresh requested (resumed after 180s)" })
        }

    @Test
    fun `asks for a refresh when the account's stream reconnects on home`() =
        runTest(dispatcher) {
            val refreshes = collectAutoRefreshes(newViewModel())
            signals.emit(RefreshSignal.StreamReconnected(account = key))
            runCurrent()
            assertEquals(1, refreshes.size)
        }

    @Test
    fun `ignores a reconnect while another timeline is shown`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val refreshes = collectAutoRefreshes(viewModel)
            viewModel.selectKind(TimelineKind.Local)
            signals.emit(RefreshSignal.StreamReconnected(account = key))
            runCurrent()
            assertEquals(emptyList(), refreshes)
        }

    @Test
    fun `asks for a refresh when the account posted`() =
        runTest(dispatcher) {
            val refreshes = collectAutoRefreshes(newViewModel())
            signals.emit(RefreshSignal.PostPublished(account = key, post = first))
            runCurrent()
            assertEquals(1, refreshes.size)
        }

    @Test
    fun `ignores another account's signals`() =
        runTest(dispatcher) {
            val refreshes = collectAutoRefreshes(newViewModel())
            val other = key.copy(userId = "2")
            signals.emit(RefreshSignal.StreamReconnected(account = other))
            signals.emit(RefreshSignal.PostPublished(account = other, post = first))
            runCurrent()
            assertEquals(emptyList(), refreshes)
        }

    @Test
    fun `forgets the new count when a refresh starts`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            stream.emit(StreamEvent.NewPost(TimelineKind.Home, first))
            runCurrent()
            assertEquals(1, viewModel.state.value.newCount)
            viewModel.onRefreshStarted()
            assertEquals(0, viewModel.state.value.newCount)
        }
}
