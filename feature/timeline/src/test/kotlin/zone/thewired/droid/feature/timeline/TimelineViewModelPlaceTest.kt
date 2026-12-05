package zone.thewired.droid.feature.timeline

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** When the view model offers the saved place of the home timeline, and when it saves a new one. */
@OptIn(ExperimentalCoroutinesApi::class)
class TimelineViewModelPlaceTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val stream = MutableSharedFlow<StreamEvent>()
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        // A stream that stays open: one that ends is reconnected for ever, and the scheduler never idles.
        session.streaming.events = { stream }
    }

    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    private fun newViewModel(
        anchors: TimelineFixtures.RecordingTimelineAnchors,
        kind: TimelineKind = TimelineKind.Home,
        account: String = key.storageKey,
    ): TimelineViewModel {
        val sessions = SessionProvider { session }
        return TimelineViewModel(
            account = account,
            initialKind = kind,
            sessions = sessions,
            sources =
                TimelineSources(
                    hub = StreamHub(sessions = sessions, scope = hubScope),
                    cache = TimelineFixtures.RecordingTimelineCache(),
                    anchors = anchors,
                ),
            store = PostStore(sessions = sessions, scope = hubScope, log = diagnostics.log),
            signals = RefreshSignals(diagnostics.log),
            log = diagnostics.log,
        )
    }

    /** What the anchors record when [postKey] is saved as the place in the home timeline. */
    private fun saved(postKey: String?): String = "save ${key.storageKey} home ${postKey ?: "null"}"

    /** The places [anchors] were told to save, in order. */
    private fun saves(anchors: TimelineFixtures.RecordingTimelineAnchors): List<String> =
        anchors.calls.filter { it.startsWith("save ") }

    /** Whether the view model left the breadcrumb [message]. */
    private fun isLogged(message: String): Boolean = diagnostics.log.entries.any { it.message == message }

    @Test
    fun `offers the saved place of the home timeline`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(TimelineFixtures.RecordingTimelineAnchors(saved = "p5"))
            advanceUntilIdle()
            assertEquals("p5", viewModel.state.value.restoreKey)
            assertTrue(isLogged("saved place present"))
        }

    @Test
    fun `offers nothing for other timelines`() =
        runTest(dispatcher) {
            val anchors = TimelineFixtures.RecordingTimelineAnchors(saved = "p5")
            val viewModel = newViewModel(anchors, kind = TimelineKind.Local)
            advanceUntilIdle()
            assertNull(viewModel.state.value.restoreKey)
            assertEquals(emptyList(), anchors.calls)
        }

    @Test
    fun `offers nothing without an account key`() =
        runTest(dispatcher) {
            val anchors = TimelineFixtures.RecordingTimelineAnchors(saved = "p5")
            val viewModel = newViewModel(anchors, account = "garbage")
            advanceUntilIdle()
            viewModel.onTopPost("a")
            advanceTimeBy(2.seconds)
            assertNull(viewModel.state.value.restoreKey)
            assertEquals(emptyList(), anchors.calls)
        }

    @Test
    fun `saves the post at the top once the reader stops scrolling`() =
        runTest(dispatcher) {
            val anchors = TimelineFixtures.RecordingTimelineAnchors()
            val viewModel = newViewModel(anchors)
            advanceUntilIdle()
            assertTrue(isLogged("saved place absent"))
            viewModel.onTopPost("a")
            viewModel.onTopPost("b")
            advanceTimeBy(500.milliseconds)
            assertEquals(emptyList(), saves(anchors))
            advanceTimeBy(1.seconds)
            assertEquals(listOf(saved("b")), saves(anchors))
            assertTrue(isLogged("place saved: a post"))
        }

    @Test
    fun `saves the top as no place`() =
        runTest(dispatcher) {
            val anchors = TimelineFixtures.RecordingTimelineAnchors()
            val viewModel = newViewModel(anchors)
            advanceUntilIdle()
            viewModel.onTopPost(null)
            advanceTimeBy(2.seconds)
            assertEquals(listOf(saved(null)), saves(anchors))
            assertTrue(isLogged("place saved: top"))
        }

    @Test
    fun `does not save while the saved place is being restored`() =
        runTest(dispatcher) {
            val anchors = TimelineFixtures.RecordingTimelineAnchors(saved = "p5")
            val viewModel = newViewModel(anchors)
            advanceUntilIdle()
            viewModel.onTopPost(null)
            advanceTimeBy(2.seconds)
            assertEquals(emptyList(), saves(anchors))
            viewModel.onRestored()
            assertNull(viewModel.state.value.restoreKey)
            assertTrue(isLogged("saved place restored"))
            viewModel.onTopPost("p5")
            advanceTimeBy(2.seconds)
            assertEquals(listOf(saved("p5")), saves(anchors))
        }

    @Test
    fun `does not save the place of other timelines`() =
        runTest(dispatcher) {
            val anchors = TimelineFixtures.RecordingTimelineAnchors()
            val local = newViewModel(anchors, kind = TimelineKind.Local)
            val switched = newViewModel(anchors)
            advanceUntilIdle()
            switched.selectKind(TimelineKind.Local)
            local.onTopPost("a")
            switched.onTopPost("a")
            advanceTimeBy(2.seconds)
            assertEquals(emptyList(), saves(anchors))
        }

    @Test
    fun `saves the home place after a switch from the timeline it opened on`() =
        runTest(dispatcher) {
            val anchors = TimelineFixtures.RecordingTimelineAnchors()
            val viewModel = newViewModel(anchors, kind = TimelineKind.Local)
            viewModel.selectKind(TimelineKind.Home)
            viewModel.onTopPost("a")
            advanceTimeBy(2.seconds)
            assertEquals(listOf(saved("a")), saves(anchors))
        }
}
