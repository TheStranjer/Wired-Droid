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
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.connected.READ_DWELL
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.database.SeenPostEntity
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.CandidateBatch
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.RankingCandidate
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.ranking.FeatureSchema
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostAction
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

/** Which Connected posts the timeline marks as new since the reader last looked. */
@OptIn(ExperimentalCoroutinesApi::class)
class TimelineViewModelNewPostsTest {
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

    /** What the phone remembers as seen. */
    private val seen = DeviceFixtures.MemorySeenPosts()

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

    /**
     * A session of a reader who chose [consent]. The server hands out the posts 1 and 2, then 3 on a second page, and
     * offers 1 and 2 as candidates.
     */
    private fun newSession(consent: ConnectedConsent?): FakeAccountSession {
        val capabilities = Capabilities(setOf(Capability.ConnectedTimeline))
        val session = FakeAccountSession(account = key, capabilities = capabilities)
        val batch = CandidateBatch(FeatureSchema.VERSION, FeatureSchema.NAMES, listOf(candidate("1"), candidate("2")))
        session.streaming.events = { stream }
        session.timelines.timeline = { _, cursor ->
            val ids = if (cursor == null) listOf("1", "2") else listOf("3")
            val next = if (cursor == null) Cursor("2") else null
            Outcome.Success(Page(ids.map { SampleData.post(it) }, next, null))
        }
        session.timelines.posts = { ids -> Outcome.Success(ids.map { SampleData.post(it) }) }
        session.discovery.connectedCandidates = { Outcome.Success(batch) }
        session.discovery.connectedPreferences = { Outcome.Success(ConnectedPreferences(consent = consent)) }
        return session
    }

    /** A candidate for the post [id]. */
    private fun candidate(id: String): RankingCandidate =
        RankingCandidate(
            postId = id,
            features = FeatureSchema.NAMES.map { 0.0 },
            serverScore = 0.5,
            isExploration = false,
            reasons = emptyList(),
        )

    /** A view model of the timeline [kind] for a reader who chose [consent], with the preferences read. */
    private fun TestScope.settled(
        consent: ConnectedConsent? = ConnectedConsent.Connected,
        kind: TimelineKind = TimelineKind.Connected,
    ): TimelineViewModel {
        val session = newSession(consent)
        val sessions = SessionProvider { session }
        val viewModel =
            TimelineViewModel(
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
                        clock = TimelineFixtures.FakeClock(),
                        device = DeviceFixtures.feed(diagnostics.log),
                        seen = DeviceFixtures.seenPosts(diagnostics.log, seen),
                    ),
                store = PostStore(sessions = sessions, scope = hubScope, log = diagnostics.log),
                signals = RefreshSignals(diagnostics.log),
                log = diagnostics.log,
            )
        runCurrent()
        return viewModel
    }

    /** Has the reader first seen the post [id] [ago]. */
    private fun haveSeen(
        id: String,
        ago: Duration = Duration.ZERO,
    ) {
        seen.rows +=
            SeenPostEntity(
                account = key.storageKey,
                postId = id,
                firstSeenAtMillis = (Clock.System.now() - ago).toEpochMilliseconds(),
                dwellMillis = 1000,
            )
    }

    /** The ids of the posts 1, 2 and 3 that [viewModel] marks new. */
    private fun marked(viewModel: TimelineViewModel): List<String> =
        listOf("1", "2", "3").filter { viewModel.state.value.isNew(SampleData.post(it)) }

    @Test
    fun `a post the reader favourited is not marked new`() =
        runTest(dispatcher) {
            haveSeen("1")
            val viewModel = settled()
            val _ = viewModel.posts.asSnapshot()

            val favourited = SampleData.post("2").copy(isFavourited = true)
            assertFalse(viewModel.state.value.isNew(favourited))
            assertTrue(viewModel.state.value.isNew(SampleData.post("2")))
        }

    @Test
    fun `replying on Connected unmarks the post and records it as read`() =
        runTest(dispatcher) {
            haveSeen("1")
            val viewModel = settled()
            val _ = viewModel.posts.asSnapshot()
            val post = SampleData.post("2")

            viewModel.onPostAction(post, PostAction.Reply)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isNew(post))
            assertTrue(post.id in viewModel.state.value.interacted)
            val row = seen.rows.single { it.postId == post.id }
            assertTrue(row.dwellMillis >= READ_DWELL.inWholeMilliseconds)
        }

    @Test
    fun `opening a thread records nothing`() =
        runTest(dispatcher) {
            val viewModel = settled()
            val _ = viewModel.posts.asSnapshot()

            viewModel.onPostAction(SampleData.post("2"), PostAction.OpenThread)
            advanceUntilIdle()

            assertEquals(emptySet(), viewModel.state.value.interacted)
            assertEquals(emptyList(), seen.rows)
        }

    @Test
    fun `an action on Home records nothing`() =
        runTest(dispatcher) {
            val viewModel = settled()
            viewModel.selectKind(TimelineKind.Home)
            runCurrent()
            val _ = viewModel.posts.asSnapshot()

            viewModel.onPostAction(SampleData.post("2"), PostAction.Reply)
            advanceUntilIdle()

            assertEquals(emptySet(), viewModel.state.value.interacted)
            assertEquals(emptyList(), seen.rows)
        }

    @Test
    fun `posts not seen before are marked new whatever keeps them seen`() =
        runTest(dispatcher) {
            haveSeen("1")
            listOf(ConnectedConsent.Connected, ConnectedConsent.Learning).forEach { consent ->
                val viewModel = settled(consent)
                val _ = viewModel.posts.asSnapshot()

                assertEquals(listOf("2", "3"), marked(viewModel))
            }
        }

    @Test
    fun `a timeline ranked on the phone is marked too`() =
        runTest(dispatcher) {
            haveSeen("1")
            val viewModel = settled(ConnectedConsent.Device)
            val _ = viewModel.posts.asSnapshot()

            assertEquals(listOf("2", "3"), marked(viewModel))
        }

    @Test
    fun `a post seen longer than a week ago counts as new`() =
        runTest(dispatcher) {
            haveSeen("1", ago = 6.days)
            haveSeen("2", ago = 8.days)
            val viewModel = settled()
            val _ = viewModel.posts.asSnapshot()

            assertEquals(listOf("2", "3"), marked(viewModel))
        }

    @Test
    fun `nothing is marked when nothing was seen before`() =
        runTest(dispatcher) {
            val viewModel = settled()
            val _ = viewModel.posts.asSnapshot()

            assertEquals(emptyList(), marked(viewModel))
        }

    @Test
    fun `a post seen after the load stays marked until the next refresh`() =
        runTest(dispatcher) {
            haveSeen("1")
            val viewModel = settled()
            val _ = viewModel.posts.asSnapshot()
            haveSeen("2")

            assertEquals(listOf("2", "3"), marked(viewModel))

            val _ = viewModel.posts.asSnapshot { refresh() }

            assertEquals(listOf("3"), marked(viewModel))
        }

    @Test
    fun `a reader who has not chosen has nothing marked`() =
        runTest(dispatcher) {
            haveSeen("1")
            val viewModel = settled(consent = null)
            val _ = viewModel.posts.asSnapshot()

            assertEquals(emptyList(), marked(viewModel))
        }

    @Test
    fun `the home timeline marks nothing, also after Connected`() =
        runTest(dispatcher) {
            haveSeen("1")
            val viewModel = settled(kind = TimelineKind.Home)
            val _ = viewModel.posts.asSnapshot()

            assertEquals(emptyList(), marked(viewModel))

            viewModel.selectKind(TimelineKind.Connected)
            runCurrent()
            val _ = viewModel.posts.asSnapshot()
            assertEquals(listOf("2", "3"), marked(viewModel))

            viewModel.selectKind(TimelineKind.Home)
            runCurrent()
            val _ = viewModel.posts.asSnapshot()
            assertEquals(emptySet(), viewModel.state.value.seenBefore)
        }
}
