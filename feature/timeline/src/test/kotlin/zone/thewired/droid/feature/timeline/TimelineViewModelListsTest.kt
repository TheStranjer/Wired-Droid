package zone.thewired.droid.feature.timeline

import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.protocol.session.TimelineList
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class TimelineViewModelListsTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val post = SampleData.post("1")
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)
    private val friends = TimelineList("7", "friends")
    private val music = TimelineList("8", "music")

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.timelines.timeline = { _, _ -> Outcome.Success(Page(listOf(post), null, null)) }
        session.lists.lists = { Outcome.Success(listOf(friends, music)) }
    }

    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    private fun newViewModel(
        kind: TimelineKind = TimelineKind.Home,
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

    @Test
    fun `loads the reader's lists for the switcher`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(listOf(friends, music), viewModel.state.value.lists)
        }

    @Test
    fun `a list failure leaves the switcher without lists`() =
        runTest(dispatcher) {
            session.lists.lists = { Outcome.Failure(SessionError.Network("down")) }
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(emptyList(), viewModel.state.value.lists)
            assertEquals(listOf(post), viewModel.posts.asSnapshot())
        }

    @Test
    fun `a hashtag timeline does not load lists`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(kind = TimelineKind.Hashtag("wired"))
            runCurrent()
            assertEquals(emptyList(), session.lists.calls)
            assertEquals(emptyList(), viewModel.state.value.lists)
        }

    @Test
    fun `a missing session skips the lists`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            runCurrent()
            assertEquals(emptyList(), session.lists.calls)
            assertEquals(emptyList(), viewModel.state.value.lists)
        }

    @Test
    fun `refreshLists loads the lists again`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            session.lists.lists = { Outcome.Success(listOf(music)) }
            viewModel.refreshLists()
            runCurrent()
            assertEquals(listOf("lists", "lists"), session.lists.calls)
            assertEquals(listOf(music), viewModel.state.value.lists)
        }

    @Test
    fun `refreshLists does nothing on a hashtag`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(kind = TimelineKind.Hashtag("wired"))
            viewModel.refreshLists()
            runCurrent()
            assertEquals(emptyList(), session.lists.calls)
        }

    @Test
    fun `selecting a list shows its timeline`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.posts.asSnapshot()
            viewModel.selectKind(TimelineKind.List("7", "friends"))
            runCurrent()
            viewModel.posts.asSnapshot()
            assertEquals(TimelineKind.List("7", "friends"), viewModel.state.value.kind)
            assertEquals("timeline List(id=7, title=friends) null", session.timelines.calls.last())
        }
}
