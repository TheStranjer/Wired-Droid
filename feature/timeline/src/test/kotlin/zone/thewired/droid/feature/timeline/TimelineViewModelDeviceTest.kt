package zone.thewired.droid.feature.timeline

import androidx.paging.testing.asSnapshot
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
import zone.thewired.droid.core.database.SeenPostEntity
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.CandidateBatch
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.RankingCandidate
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.ranking.FeatureSchema
import zone.thewired.droid.core.ranking.PersonalModel
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.feature.timeline.impressions.VisibleItem
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

/** How the timeline serves a reader who chose to have Connected ranked on the phone. */
@OptIn(ExperimentalCoroutinesApi::class)
class TimelineViewModelDeviceTest {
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

    /** The saved home timeline. */
    private val cache = TimelineFixtures.RecordingTimelineCache()

    /** What the phone keeps of the served posts. */
    private val impressions = DeviceFixtures.MemoryImpressions()

    /** What the phone remembers as seen. */
    private val seen = DeviceFixtures.MemorySeenPosts()

    /** The reader's model, which prefers the authors they follow. */
    private val models = DeviceFixtures.MemoryModels()

    /** The time dwell is measured with. */
    private val clock = TimelineFixtures.FakeClock()

    /** Puts the test dispatcher in the main one's place and trains the reader's model. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        models.saved[key] =
            PersonalModel(
                schema = FeatureSchema.VERSION,
                weights = FeatureSchema.NAMES.map { if (it == "followed") 5.0 else 0.0 } + 0.0,
                bias = 0.0,
                trainedAtMillis = 0,
                rows = 300,
            )
    }

    /** Stops the hub and gives the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    /** A session whose reader chose [consent], with two candidates and a server-ranked Connected timeline. */
    private fun newSession(consent: ConnectedConsent? = ConnectedConsent.Device): FakeAccountSession {
        val capabilities = Capabilities(setOf(Capability.ConnectedTimeline))
        val session = FakeAccountSession(account = key, capabilities = capabilities)
        val candidates = listOf(candidate("1"), candidate("2", isFollowed = true))
        val batch = CandidateBatch(FeatureSchema.VERSION, FeatureSchema.NAMES, candidates)
        session.streaming.events = { stream }
        session.timelines.timeline = { _, _ -> Outcome.Success(Page(listOf(SampleData.post("9")), null, null)) }
        session.timelines.posts = { ids -> Outcome.Success(ids.map { SampleData.post(it) }) }
        session.discovery.connectedCandidates = { Outcome.Success(batch) }
        session.discovery.connectedPreferences = { Outcome.Success(ConnectedPreferences(consent = consent)) }
        session.discovery.saveConnectedPreferences = { change ->
            Outcome.Success(ConnectedPreferences(consent = change.consent))
        }
        return session
    }

    /** A candidate for the post [id], by a followed author when [isFollowed]. */
    private fun candidate(
        id: String,
        isFollowed: Boolean = false,
    ): RankingCandidate =
        RankingCandidate(
            postId = id,
            features = FeatureSchema.NAMES.map { if (it == "followed" && isFollowed) 1.0 else 0.0 },
            serverScore = 0.5,
            isExploration = false,
            reasons = emptyList(),
        )

    /** A repository that reads through [session]. */
    private fun newRepository(session: FakeAccountSession): ConnectedPreferencesRepository =
        ConnectedPreferencesRepository(sessions = { session }, log = diagnostics.log)

    /** A view model of the timeline [kind] that finds its session through [sessions] and shares [repository]. */
    private fun newViewModel(
        session: FakeAccountSession,
        kind: TimelineKind = TimelineKind.Connected,
        repository: ConnectedPreferencesRepository = newRepository(session),
        sessions: SessionProvider = SessionProvider { session },
    ): TimelineViewModel =
        TimelineViewModel(
            account = key.storageKey,
            initialKind = kind,
            sessions = sessions,
            sources =
                TimelineSources(
                    hub = StreamHub(sessions = sessions, scope = hubScope),
                    cache = cache,
                    anchors = TimelineFixtures.RecordingTimelineAnchors(),
                    markers = TimelineFixtures.markerSync(sessions, hubScope, diagnostics.log),
                    connected = repository,
                    defaults = TimelineFixtures.FakeDefaultTimelines(),
                    clock = clock,
                    device = DeviceFixtures.feed(diagnostics.log, impressions, models),
                    seen = DeviceFixtures.seenPosts(diagnostics.log, seen),
                ),
            store = PostStore(sessions = sessions, scope = hubScope, log = diagnostics.log),
            signals = RefreshSignals(diagnostics.log),
            log = diagnostics.log,
        )

    /** A view model over [session] that has read the reader's preferences. */
    private fun TestScope.settled(
        session: FakeAccountSession,
        kind: TimelineKind = TimelineKind.Connected,
    ): TimelineViewModel {
        val viewModel = newViewModel(session, kind)
        runCurrent()
        return viewModel
    }

    /** The server-ranked reads of Connected that [session] saw. */
    private fun serverReads(session: FakeAccountSession): List<String> =
        session.timelines.calls.filter { it.startsWith("timeline Connected") }

    /** The ids of the posts [viewModel] shows. */
    private suspend fun shownIds(viewModel: TimelineViewModel): List<String> =
        viewModel.posts.asSnapshot().map { it.id }

    /** A post with the id [id] that the reader has liked and boosted where [isMine]. */
    private fun post(
        id: String,
        isMine: Boolean = false,
    ): Post = SampleData.post(id).copy(isFavourited = isMine, isBoosted = isMine)

    @Test
    fun `a device reader's Connected timeline is ranked on the phone`() =
        runTest(dispatcher) {
            val session = newSession()
            val viewModel = settled(session)

            assertEquals(listOf("2", "1"), shownIds(viewModel))
            assertEquals(listOf("posts 2,1"), session.timelines.calls.filter { it.startsWith("posts") })
            assertEquals(emptyList(), serverReads(session))
        }

    @Test
    fun `a consent already known is used before the preferences arrive`() =
        runTest(dispatcher) {
            val session = newSession()
            val repository = newRepository(session)
            val _ = repository.refresh(key)
            val viewModel = newViewModel(session, repository = repository)

            assertEquals(listOf("2", "1"), shownIds(viewModel))
            assertEquals(emptyList(), serverReads(session))
        }

    @Test
    fun `other consents read Connected from the server`() =
        runTest(dispatcher) {
            listOf(ConnectedConsent.Connected, ConnectedConsent.Learning, null).forEach { consent ->
                val session = newSession(consent)
                val viewModel = settled(session)

                assertEquals(listOf("9"), shownIds(viewModel))
                assertEquals(listOf("timeline Connected null"), serverReads(session))
                assertFalse("connectedCandidates 500" in session.discovery.calls)
            }
        }

    /** Has the reader seen the post [id] just now, for [dwellMillis]. */
    private fun haveSeen(
        id: String,
        dwellMillis: Long = 1000,
    ) {
        val now = Clock.System.now().toEpochMilliseconds()
        seen.rows +=
            SeenPostEntity(
                account = key.storageKey,
                postId = id,
                firstSeenAtMillis = now,
                dwellMillis = dwellMillis,
            )
    }

    /** A session of a reader who chose [consent], whose server ranks the posts 7, 8 and 9. */
    private fun rankedSession(consent: ConnectedConsent): FakeAccountSession {
        val session = newSession(consent)
        val posts = listOf("7", "8", "9").map { SampleData.post(it) }
        session.timelines.timeline = { _, _ -> Outcome.Success(Page(posts, null, null)) }
        return session
    }

    @Test
    fun `a connected reader's server pages have the seen posts sunk`() =
        runTest(dispatcher) {
            haveSeen("7")
            haveSeen("8", dwellMillis = 4000)
            val viewModel = settled(rankedSession(ConnectedConsent.Connected))

            assertEquals(listOf("9", "7"), shownIds(viewModel))
        }

    @Test
    fun `a learning reader's server pages are left as they are`() =
        runTest(dispatcher) {
            haveSeen("7")
            val viewModel = settled(rankedSession(ConnectedConsent.Learning))

            assertEquals(listOf("7", "8", "9"), shownIds(viewModel))
        }

    @Test
    fun `a page that beats the preferences asks for them before it sinks`() =
        runTest(dispatcher) {
            haveSeen("7")
            // A server not known to offer Connected is not asked for preferences until a page needs them.
            val session = FakeAccountSession(account = key)
            session.streaming.events = { stream }
            session.discovery.connectedPreferences = {
                Outcome.Success(ConnectedPreferences(consent = ConnectedConsent.Connected))
            }
            val viewModel = newViewModel(session)
            runCurrent()
            val posts = listOf("7", "8").map { SampleData.post(it) }

            val pages = viewModel.serverPages(TimelineKind.Connected) { Outcome.Success(Page(posts, null, null)) }

            assertEquals(listOf("8", "7"), pages.asSnapshot().map { it.id })
            assertEquals(1, session.discovery.calls.count { it == "connectedPreferences" })
        }

    @Test
    fun `the list is read anew when the consent turns to the phone and back`() =
        runTest(dispatcher) {
            val viewModel = settled(newSession(ConnectedConsent.Connected))
            assertEquals(listOf("9"), shownIds(viewModel))

            viewModel.chooseConsent(ConnectedConsent.Device)
            runCurrent()
            assertEquals(listOf("2", "1"), shownIds(viewModel))

            viewModel.chooseConsent(ConnectedConsent.Connected)
            runCurrent()
            assertEquals(listOf("9"), shownIds(viewModel))
        }

    @Test
    fun `home stays on the cache for device readers`() =
        runTest(dispatcher) {
            val session = newSession()
            val viewModel = settled(session, kind = TimelineKind.Home)

            assertEquals(listOf("9"), shownIds(viewModel))
            assertEquals(listOf("pages ${key.storageKey} home"), cache.calls)
            assertFalse("connectedCandidates 500" in session.discovery.calls)
        }

    @Test
    fun `without a session the device timeline fails as signed out`() =
        runTest(dispatcher) {
            val session = newSession()
            val viewModel = newViewModel(session, sessions = { null })

            val outcome = viewModel.loadDevice(key, null)

            assertEquals(Outcome.Failure(SessionError.Unauthorized), outcome)
            assertEquals(emptyList(), session.discovery.calls.filter { it.startsWith("connectedCandidates") })
        }

    @Test
    fun `a device reader's dwell is kept on the phone`() =
        runTest(dispatcher) {
            val session = newSession()
            val viewModel = settled(session)

            viewModel.onListLayout(listOf(VisibleItem("1", 0, 100)), 0, 1000)
            clock.advance(2.seconds)
            viewModel.onAppForeground(isInFront = false)
            runCurrent()

            assertEquals(listOf("dwell 1 2000"), impressions.calls)
            val remembered = seen.rows.map { Triple(it.account, it.postId, it.dwellMillis) }
            assertEquals(listOf(Triple(key.storageKey, "1", 2000L)), remembered)
            assertEquals(emptyList(), session.discovery.calls.filter { it.startsWith("reportImpressions") })
            // Leaving Connected ends the minute-by-minute keeping, which virtual time would otherwise never outrun.
            viewModel.selectKind(TimelineKind.Home)
        }

    @Test
    fun `liking, boosting, quoting or replying marks the post engaged`() =
        runTest(dispatcher) {
            val viewModel = settled(newSession())

            viewModel.onPostAction(post("1"), PostAction.ToggleFavourite)
            viewModel.onPostAction(post("2"), PostAction.ToggleBoost)
            viewModel.onPostAction(post("3"), PostAction.Quote)
            viewModel.onPostAction(post("4"), PostAction.Reply)
            runCurrent()

            assertEquals(listOf("engaged 1", "engaged 2", "engaged 3", "engaged 4"), impressions.calls)
        }

    @Test
    fun `un-liking and opening a thread do not`() =
        runTest(dispatcher) {
            val viewModel = settled(newSession())

            viewModel.onPostAction(post("1", isMine = true), PostAction.ToggleFavourite)
            viewModel.onPostAction(post("2", isMine = true), PostAction.ToggleBoost)
            viewModel.onPostAction(post("3"), PostAction.OpenThread)
            runCurrent()

            assertEquals(emptyList(), impressions.calls)
        }

    @Test
    fun `engagement is not recorded for other consents`() =
        runTest(dispatcher) {
            val learning = settled(newSession(ConnectedConsent.Learning))
            val home = settled(newSession(), kind = TimelineKind.Home)

            learning.onPostAction(post("1"), PostAction.Reply)
            home.onPostAction(post("2"), PostAction.Reply)
            runCurrent()

            assertEquals(emptyList(), impressions.calls)
        }
}
