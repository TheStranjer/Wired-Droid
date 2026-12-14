package zone.thewired.droid.feature.timeline

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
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
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.data.timeline.PlaceJump
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Marker
import zone.thewired.droid.core.protocol.session.Outcome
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
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** When the view model offers the saved place of the home timeline, and when it saves a new one. */
@OptIn(ExperimentalCoroutinesApi::class)
class TimelineViewModelPlaceTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private var session = FakeAccountSession(account = key)
    private val stream = MutableSharedFlow<StreamEvent>()
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)
    private val handled = TimelineFixtures.MemoryHandledMarkers()

    /** What shares the reading place, over the session the account has when first used. */
    private val markers by lazy {
        TimelineFixtures.markerSync(
            sessions = SessionProvider { session },
            scope = hubScope,
            log = diagnostics.log,
            handled = handled,
        )
    }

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
                    markers = markers,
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
    }

    /** What the anchors record when [postKey] is saved as the place in the home timeline. */
    private fun saved(postKey: String?): String = "save ${key.storageKey} home ${postKey ?: "null"}"

    /** The places [anchors] were told to save, in order. */
    private fun saves(anchors: TimelineFixtures.RecordingTimelineAnchors): List<String> =
        anchors.calls.filter { it.startsWith("save ") }

    /** Whether the view model left the breadcrumb [message]. */
    private fun isLogged(message: String): Boolean = diagnostics.log.entries.any { it.message == message }

    /** Gives the account a server with a home marker at [entryId], or never set when null. */
    private fun keepMarker(entryId: String?) {
        session = FakeAccountSession(account = key, capabilities = Capabilities(setOf(Capability.HomeMarker)))
        session.streaming.events = { stream }
        session.timelines.homeMarker = {
            Outcome.Success(entryId?.let { Marker(lastReadId = it, version = 6) })
        }
        session.timelines.saveHomeMarker = { Outcome.Success(null) }
    }

    /** Asks for the home timeline to go to the entry "500", read elsewhere. */
    private fun requestJump() {
        markers.jumps.request(PlaceJump(account = key, entryId = "500", version = 9))
    }

    @Test
    fun `records the version of the marker it restores from`() =
        runTest(dispatcher) {
            keepMarker("200")
            val viewModel = newViewModel(TimelineFixtures.RecordingTimelineAnchors(saved = "100"))
            advanceUntilIdle()
            assertEquals(6L, viewModel.state.value.markerVersion)
            assertEquals(mapOf(key to 6L), handled.versions)
        }

    @Test
    fun `offers a place read elsewhere after the one it opened with, without saving on the way`() =
        runTest(dispatcher) {
            val anchors = TimelineFixtures.RecordingTimelineAnchors()
            val viewModel = newViewModel(anchors)
            advanceUntilIdle()
            requestJump()
            advanceUntilIdle()
            assertEquals("500", viewModel.state.value.restoreKey)
            assertEquals(9L, viewModel.state.value.markerVersion)
            assertEquals(0, viewModel.state.value.listGeneration)
            viewModel.onTopPost("a")
            advanceTimeBy(2.seconds)
            assertEquals(emptyList(), saves(anchors))
        }

    @Test
    fun `shows home with a new list for a place read elsewhere while on another timeline`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(TimelineFixtures.RecordingTimelineAnchors(), kind = TimelineKind.Local)
            advanceUntilIdle()
            requestJump()
            advanceUntilIdle()
            assertEquals(TimelineKind.Home, viewModel.state.value.kind)
            assertEquals("500", viewModel.state.value.restoreKey)
            assertEquals(1, viewModel.state.value.listGeneration)
        }

    @Test
    fun `a timeline without the switcher takes no jump`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(TimelineFixtures.RecordingTimelineAnchors(), kind = TimelineKind.Bookmarks)
            advanceUntilIdle()
            requestJump()
            advanceUntilIdle()
            assertNull(viewModel.state.value.restoreKey)
        }

    @Test
    fun `offers the server's place when it is newer than the device's`() =
        runTest(dispatcher) {
            keepMarker("200")
            val viewModel = newViewModel(TimelineFixtures.RecordingTimelineAnchors(saved = "100"))
            advanceUntilIdle()
            assertEquals("200", viewModel.state.value.restoreKey)
            assertEquals(6L, viewModel.state.value.markerVersion)
            assertTrue(isLogged("server place is newer, version 6"))
        }

    @Test
    fun `offers the device's place when it is newer than the server's`() =
        runTest(dispatcher) {
            keepMarker("100")
            val viewModel = newViewModel(TimelineFixtures.RecordingTimelineAnchors(saved = "200"))
            advanceUntilIdle()
            assertEquals("200", viewModel.state.value.restoreKey)
            assertNull(viewModel.state.value.markerVersion)
        }

    @Test
    fun `offers the server's place when the device has none`() =
        runTest(dispatcher) {
            keepMarker("300")
            val viewModel = newViewModel(TimelineFixtures.RecordingTimelineAnchors())
            advanceUntilIdle()
            assertEquals("300", viewModel.state.value.restoreKey)
            assertEquals(6L, viewModel.state.value.markerVersion)
        }

    @Test
    fun `goes by the device's place when the server does not answer`() =
        runTest(dispatcher) {
            keepMarker("300")
            session.timelines.homeMarker = { awaitCancellation() }
            val viewModel = newViewModel(TimelineFixtures.RecordingTimelineAnchors(saved = "100"))
            advanceTimeBy(4.seconds)
            assertNull(viewModel.state.value.restoreKey)
            advanceTimeBy(2.seconds)
            assertEquals("100", viewModel.state.value.restoreKey)
        }

    @Test
    fun `sends a saved post to the server but not the top`() =
        runTest(dispatcher) {
            keepMarker(null)
            val viewModel = newViewModel(TimelineFixtures.RecordingTimelineAnchors())
            advanceUntilIdle()
            viewModel.onTopPost("400")
            advanceUntilIdle()
            viewModel.onTopPost(null)
            advanceUntilIdle()
            assertEquals(
                listOf("saveHomeMarker 400"),
                session.timelines.calls.filter { it.startsWith("saveHomeMarker") },
            )
        }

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
    fun `a saved place waits while another timeline is shown`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(TimelineFixtures.RecordingTimelineAnchors(saved = "p5"))
            viewModel.selectKind(TimelineKind.Local)
            advanceUntilIdle()
            assertNull(viewModel.state.value.restoreKey)
            assertTrue(isLogged("saved place waits for home"))
            viewModel.selectKind(TimelineKind.Home)
            advanceUntilIdle()
            assertEquals("p5", viewModel.state.value.restoreKey)
            assertEquals(1, viewModel.state.value.listGeneration)
        }

    @Test
    fun `a restored place is not offered again after a switch`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(TimelineFixtures.RecordingTimelineAnchors(saved = "p5"))
            advanceUntilIdle()
            viewModel.onRestored()
            viewModel.selectKind(TimelineKind.Local)
            advanceUntilIdle()
            viewModel.selectKind(TimelineKind.Home)
            advanceUntilIdle()
            assertNull(viewModel.state.value.restoreKey)
            assertEquals(0, viewModel.state.value.listGeneration)
        }

    @Test
    fun `a place read elsewhere replaces a saved place still waiting`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(TimelineFixtures.RecordingTimelineAnchors(saved = "p5"))
            viewModel.selectKind(TimelineKind.Local)
            advanceUntilIdle()
            requestJump()
            advanceUntilIdle()
            assertEquals(TimelineKind.Home, viewModel.state.value.kind)
            assertEquals("500", viewModel.state.value.restoreKey)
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
