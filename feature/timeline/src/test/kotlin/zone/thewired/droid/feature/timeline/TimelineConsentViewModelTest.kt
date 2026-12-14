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
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostNavigationEvent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock

/** How the timeline asks how far to opt in to Connected, and keeps to the answer. */
@OptIn(ExperimentalCoroutinesApi::class)
class TimelineConsentViewModelTest {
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

    /** A server with both discovery timelines. */
    private val both = Capabilities(setOf(Capability.ConnectedTimeline, Capability.TrendingPosts))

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

    /** A session of a server with [capabilities], whose reader has the choice [consent] saved. */
    private fun newSession(
        capabilities: Capabilities = both,
        consent: ConnectedConsent? = null,
    ): FakeAccountSession {
        val session = FakeAccountSession(account = key, capabilities = capabilities)
        session.timelines.timeline = { _, _ -> Outcome.Success(Page(emptyList(), null, null)) }
        session.streaming.events = { stream }
        session.discovery.connectedPreferences = { Outcome.Success(ConnectedPreferences(consent = consent)) }
        session.discovery.saveConnectedPreferences = { change ->
            Outcome.Success(ConnectedPreferences(consent = change.consent))
        }
        return session
    }

    /** A repository that reads through [session]. */
    private fun newRepository(session: FakeAccountSession): ConnectedPreferencesRepository =
        ConnectedPreferencesRepository(sessions = { session }, log = diagnostics.log)

    /** A view model of the timeline [kind] over [session], sharing [repository]. */
    private fun newViewModel(
        session: FakeAccountSession,
        kind: TimelineKind = TimelineKind.Connected,
        repository: ConnectedPreferencesRepository = newRepository(session),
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
                    anchors = TimelineFixtures.RecordingTimelineAnchors(),
                    markers = TimelineFixtures.markerSync(sessions, hubScope, diagnostics.log),
                    connected = repository,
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

    /** Collects the view model's events as a screen would; the list grows as they arrive. */
    private fun TestScope.collectEvents(viewModel: TimelineViewModel): List<PostNavigationEvent> {
        val events = mutableListOf<PostNavigationEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** Whether [viewModel] asks the reader now. */
    private fun isAsked(viewModel: TimelineViewModel): Boolean = viewModel.state.value.isConsentAsked()

    @Test
    fun `a reader who never chose is asked on the Connected timeline`() =
        runTest(dispatcher) {
            val session = newSession()
            val viewModel = newViewModel(session)
            runCurrent()
            assertTrue(isAsked(viewModel))
            assertEquals(1, session.discovery.calls.count { it == "connectedPreferences" })
        }

    @Test
    fun `the question waits for the Connected timeline`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(newSession(), kind = TimelineKind.Home)
            runCurrent()
            assertFalse(isAsked(viewModel))
            viewModel.selectKind(TimelineKind.Connected)
            runCurrent()
            assertTrue(isAsked(viewModel))
        }

    @Test
    fun `a server without Connected is never asked`() =
        runTest(dispatcher) {
            val session = newSession(capabilities = Capabilities(setOf(Capability.TrendingPosts)))
            val viewModel = newViewModel(session, kind = TimelineKind.Trending)
            runCurrent()
            assertFalse(isAsked(viewModel))
            assertFalse("connectedPreferences" in session.discovery.calls)
        }

    @Test
    fun `choosing saves the consent and stops asking`() =
        runTest(dispatcher) {
            val session = newSession()
            val viewModel = newViewModel(session)
            runCurrent()
            viewModel.chooseConsent(ConnectedConsent.Learning)
            runCurrent()
            assertFalse(isAsked(viewModel))
            assertContains(session.discovery.calls, "saveConnectedPreferences")
            assertEquals(TimelineKind.Connected, viewModel.state.value.kind)
        }

    @Test
    fun `a failed save says why and keeps asking`() =
        runTest(dispatcher) {
            val session = newSession()
            session.discovery.saveConnectedPreferences = { Outcome.Failure(SessionError.Forbidden) }
            val viewModel = newViewModel(session)
            val events = collectEvents(viewModel)
            viewModel.chooseConsent(ConnectedConsent.Learning)
            runCurrent()
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.Forbidden)), events)
            assertTrue(isAsked(viewModel))
        }

    @Test
    fun `later puts the question off`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(newSession())
            runCurrent()
            viewModel.postponeConsent()
            runCurrent()
            assertFalse(isAsked(viewModel))
            assertEquals(TimelineKind.Connected, viewModel.state.value.kind)
        }

    @Test
    fun `turning Connected off shows home and offers trending instead`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(newSession(consent = ConnectedConsent.Off))
            runCurrent()
            assertEquals(TimelineKind.Home, viewModel.state.value.kind)
            assertEquals(TimelineKind.Trending, viewModel.state.value.discovery)
        }

    @Test
    fun `turning Connected off on a server without trends offers no discovery timeline`() =
        runTest(dispatcher) {
            val session = newSession(capabilities = Capabilities(setOf(Capability.ConnectedTimeline)))
            val viewModel = newViewModel(session)
            runCurrent()
            viewModel.chooseConsent(ConnectedConsent.Off)
            runCurrent()
            assertEquals(TimelineKind.Home, viewModel.state.value.kind)
            assertNull(viewModel.state.value.discovery)
        }

    @Test
    fun `a known consent of off is used before the server answers`() =
        runTest(dispatcher) {
            val session = newSession(consent = ConnectedConsent.Off)
            val repository = newRepository(session)
            val _ = repository.refresh(key)
            val viewModel = newViewModel(session, repository = repository)
            runCurrent()
            assertEquals(TimelineKind.Trending, viewModel.state.value.discovery)
            assertEquals(TimelineKind.Home, viewModel.state.value.kind)
            assertEquals(1, session.discovery.calls.count { it == "connectedPreferences" })
        }

    @Test
    fun `an account key that does not parse is never asked`() =
        runTest(dispatcher) {
            val session = newSession()
            val viewModel = newViewModel(session, account = "nonsense")
            runCurrent()
            viewModel.chooseConsent(ConnectedConsent.Learning)
            viewModel.postponeConsent()
            runCurrent()
            assertFalse(isAsked(viewModel))
            assertEquals(emptyList<String>(), session.discovery.calls)
        }
}
