package zone.thewired.droid.feature.timeline

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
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
import zone.thewired.droid.core.data.timeline.DefaultTimeline
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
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
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.time.Clock

/** How the timeline opens on the one the account chose as its default. */
@OptIn(ExperimentalCoroutinesApi::class)
class TimelineDefaultViewModelTest {
    /** Prints the breadcrumbs of a failing test. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The dispatcher everything runs on. */
    private val dispatcher = StandardTestDispatcher()

    /** The account whose timeline is shown. */
    private val key = SampleData.accountKey()

    /** The live updates, which never come. */
    private val stream = MutableSharedFlow<StreamEvent>()

    /** Where the hub and the store run. */
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)

    /** A server that ranks a Connected timeline. */
    private val ranked = Capabilities(setOf(Capability.ConnectedTimeline))

    /** A server with trending posts and no Connected timeline. */
    private val trending = Capabilities(setOf(Capability.TrendingPosts))

    /** Puts the test dispatcher in the main one's place. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    /** Stops the hub and gives the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    /** A session of a server with [capabilities]. */
    private fun newSession(capabilities: Capabilities = Capabilities.NONE): FakeAccountSession {
        val session = FakeAccountSession(account = key, capabilities = capabilities)
        session.timelines.timeline = { _, _ -> Outcome.Success(Page(emptyList(), null, null)) }
        session.streaming.events = { stream }
        return session
    }

    /** A repository that reads through [session]. */
    private fun newRepository(session: FakeAccountSession): ConnectedPreferencesRepository =
        ConnectedPreferencesRepository(sessions = { session }, log = diagnostics.log)

    /** A home view model over [session] whose account chose as [defaults] says. */
    private fun newViewModel(
        defaults: TimelineFixtures.FakeDefaultTimelines,
        session: FakeAccountSession = newSession(),
        repository: ConnectedPreferencesRepository = newRepository(session),
        account: String = key.storageKey,
    ): TimelineViewModel {
        val sessions = SessionProvider { session }
        return TimelineViewModel(
            account = account,
            initialKind = TimelineKind.Home,
            sessions = sessions,
            sources =
                TimelineSources(
                    hub = StreamHub(sessions = sessions, scope = hubScope),
                    cache = TimelineFixtures.RecordingTimelineCache(),
                    anchors = TimelineFixtures.RecordingTimelineAnchors(),
                    markers = TimelineFixtures.markerSync(sessions, hubScope, diagnostics.log),
                    connected = repository,
                    defaults = defaults,
                    clock = Clock.System,
                    device = DeviceFixtures.feed(diagnostics.log),
                    seen = DeviceFixtures.seenPosts(diagnostics.log),
                ),
            store = PostStore(sessions = sessions, scope = hubScope, log = diagnostics.log),
            signals = RefreshSignals(diagnostics.log),
            log = diagnostics.log,
        )
    }

    /** The kind shown after a view model of [choice] over [session] opened its default. */
    private fun TestScope.opened(
        choice: DefaultTimeline,
        session: FakeAccountSession = newSession(),
    ): TimelineKind {
        val viewModel = newViewModel(TimelineFixtures.FakeDefaultTimelines(choice), session)
        viewModel.openDefault()
        runCurrent()
        return viewModel.state.value.kind
    }

    /** The breadcrumbs left so far. */
    private fun messages(): List<String> = diagnostics.log.entries.map { it.message }

    @Test
    fun `opens on the chosen timeline`() =
        runTest(dispatcher) {
            assertEquals(TimelineKind.Local, opened(DefaultTimeline.Local))
        }

    @Test
    fun `Connected opens where the server ranks it`() =
        runTest(dispatcher) {
            assertEquals(TimelineKind.Connected, opened(DefaultTimeline.Connected, newSession(ranked)))
        }

    @Test
    fun `Connected stays home where the server does not rank it`() =
        runTest(dispatcher) {
            assertEquals(TimelineKind.Home, opened(DefaultTimeline.Connected, newSession(trending)))
            assertContains(messages(), "default Connected not offered, staying on Home")
        }

    @Test
    fun `Connected stays home for a reader who turned it off`() =
        runTest(dispatcher) {
            val session = newSession(ranked)
            session.discovery.connectedPreferences = {
                Outcome.Success(ConnectedPreferences(consent = ConnectedConsent.Off))
            }
            val repository = newRepository(session)
            val _ = repository.refresh(key)
            val defaults = TimelineFixtures.FakeDefaultTimelines(DefaultTimeline.Connected)
            val viewModel = newViewModel(defaults, session, repository)
            viewModel.openDefault()
            runCurrent()
            assertEquals(TimelineKind.Home, viewModel.state.value.kind)
            assertContains(messages(), "default Connected not offered, staying on Home")
        }

    @Test
    fun `trending opens where the server has trends and no Connected`() =
        runTest(dispatcher) {
            assertEquals(TimelineKind.Trending, opened(DefaultTimeline.Trending, newSession(trending)))
        }

    @Test
    fun `trending stays home on a server with Connected`() =
        runTest(dispatcher) {
            val both = Capabilities(setOf(Capability.ConnectedTimeline, Capability.TrendingPosts))
            assertEquals(TimelineKind.Home, opened(DefaultTimeline.Trending, newSession(both)))
        }

    @Test
    fun `a timeline the reader already picked is kept`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(TimelineFixtures.FakeDefaultTimelines(DefaultTimeline.Local))
            viewModel.openDefault()
            viewModel.selectKind(TimelineKind.Federated)
            runCurrent()
            assertEquals(TimelineKind.Federated, viewModel.state.value.kind)
        }

    @Test
    fun `opening syncs the choice for next time`() =
        runTest(dispatcher) {
            val defaults = TimelineFixtures.FakeDefaultTimelines()
            val viewModel = newViewModel(defaults)
            viewModel.openDefault()
            runCurrent()
            assertEquals(listOf(key), defaults.syncs)
        }

    @Test
    fun `an account key that does not parse opens nothing`() =
        runTest(dispatcher) {
            val defaults = TimelineFixtures.FakeDefaultTimelines(DefaultTimeline.Local)
            val viewModel = newViewModel(defaults, account = "nonsense")
            viewModel.openDefault()
            runCurrent()
            assertEquals(TimelineKind.Home, viewModel.state.value.kind)
            assertEquals(emptyList(), defaults.syncs)
        }
}
