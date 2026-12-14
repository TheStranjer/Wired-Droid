package zone.thewired.droid.feature.timeline

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.refresh.RefreshSignal
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.data.timeline.DefaultTimeline
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostNavigation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/** How often the timeline asks the server for its first page, which makes a Connected server rank the feed anew. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TimelineRouteLoadTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session =
        FakeAccountSession(account = key, capabilities = Capabilities(setOf(Capability.ConnectedTimeline)))
    private val hubScope = CoroutineScope(SupervisorJob())
    private val signals = RefreshSignals(compose.log)
    private val defaults = TimelineFixtures.FakeDefaultTimelines()

    /** The view model of the timeline that [show] put on screen. */
    private lateinit var shown: TimelineViewModel

    /** What a first page waits for before it is answered, or null when it is answered at once. */
    private var held: CompletableDeferred<Unit>? = null

    @After
    fun tearDown() {
        hubScope.cancel()
    }

    /** Puts the timeline [kind] on screen, for a reader who lets Connected learn, with two pages to read. */
    private fun show(
        kind: TimelineKind,
        startsOnDefault: Boolean = false,
    ) {
        session.timelines.timeline = { _, cursor -> Outcome.Success(page(cursor)) }
        session.discovery.connectedPreferences = {
            Outcome.Success(ConnectedPreferences(consent = ConnectedConsent.Learning))
        }
        val viewModel = newViewModel(kind)
        shown = viewModel
        compose.setContent {
            WiredTheme {
                TimelineRoute(
                    account = key.storageKey,
                    kind = kind,
                    navigation = navigation(),
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                    startsOnDefault = startsOnDefault,
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("Hello timeline 1", substring = true), timeoutMillis = WAIT_MILLIS)
    }

    /** A view model over the fakes that starts on [kind]. */
    private fun newViewModel(kind: TimelineKind): TimelineViewModel {
        val sessions = SessionProvider { session }
        return TimelineViewModel(
            account = key.storageKey,
            initialKind = kind,
            sessions = sessions,
            sources =
                TimelineSources(
                    hub = StreamHub(sessions = sessions, scope = hubScope),
                    cache = TimelineFixtures.RecordingTimelineCache(),
                    anchors = TimelineFixtures.RecordingTimelineAnchors(),
                    markers = TimelineFixtures.markerSync(sessions, hubScope, compose.log),
                    connected = ConnectedPreferencesRepository(sessions = sessions, log = compose.log),
                    defaults = defaults,
                    clock = Clock.System,
                    device = DeviceFixtures.feed(compose.log),
                    seen = DeviceFixtures.seenPosts(compose.log),
                ),
            store = PostStore(sessions = sessions, scope = hubScope, log = compose.log),
            signals = signals,
            log = compose.log,
        )
    }

    /** Destinations that go nowhere: these tests only count loads. */
    private fun navigation(): TimelineNavigation =
        TimelineNavigation(
            post =
                PostNavigation(
                    onOpenThread = {},
                    onOpenProfile = {},
                    onOpenMedia = { _, _ -> },
                    onReply = {},
                    onQuote = {},
                    onOpenEngagement = { _, _ -> },
                    onOpenHashtag = {},
                    onEdit = {},
                ),
            onCompose = {},
            onScrobble = {},
        )

    /** The first page, or the one after it at [cursor], once nothing holds it back. */
    private suspend fun page(cursor: Cursor?): Page<Post> {
        if (cursor == null) held?.await()
        val start = if (cursor == null) 0 else PAGE_SIZE
        val posts = (start + 1..start + PAGE_SIZE).map { TimelineFixtures.post("$it") }
        val next = if (cursor == null) Cursor(value = "page=A&offset=$PAGE_SIZE") else null
        return Page(posts, next = next, previous = null)
    }

    /** How often the first page of [kind] was asked for. */
    private fun firstLoads(kind: TimelineKind): Int = session.timelines.calls.count { it == "timeline $kind null" }

    /** Waits until the reader's Connected preferences are on screen and everything they set off has run. */
    private fun awaitPreferences() {
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { shown.state.value.connectedPreferences != null }
        compose.waitForIdle()
    }

    /** Pulls the list down and waits for the first page of [kind] to be asked for again. */
    private fun pull(kind: TimelineKind) {
        val loads = firstLoads(kind)
        compose.onRoot().performTouchInput { swipeDown(startY = height * SWIPE_START, endY = bottom) }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { firstLoads(kind) > loads }
        compose.waitForIdle()
    }

    @Test
    fun `opening Connected and pulling once each load the first page once`() {
        show(kind = TimelineKind.Connected)
        awaitPreferences()
        assertEquals(1, firstLoads(TimelineKind.Connected))
        pull(TimelineKind.Connected)
        assertEquals(2, firstLoads(TimelineKind.Connected))
    }

    @Test
    fun `a home screen that opens on Connected loads its first page once`() {
        defaults.choice = DefaultTimeline.Connected
        show(kind = TimelineKind.Home, startsOnDefault = true)
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { firstLoads(TimelineKind.Connected) > 0 }
        awaitPreferences()
        assertEquals(1, firstLoads(TimelineKind.Connected))
    }

    @Test
    fun `opening home and pulling once each load the first page once`() {
        show(kind = TimelineKind.Home)
        compose.waitForIdle()
        assertEquals(1, firstLoads(TimelineKind.Home))
        pull(TimelineKind.Home)
        assertEquals(2, firstLoads(TimelineKind.Home))
    }

    @Test
    fun `coming back while a pull is loading does not ask for the first page again`() {
        show(kind = TimelineKind.Connected)
        awaitPreferences()
        val answer = CompletableDeferred<Unit>()
        held = answer
        pull(TimelineKind.Connected)
        compose.runOnIdle { signals.emit(RefreshSignal.Resumed(awayFor = 3.minutes)) }
        compose.waitForIdle()
        assertEquals(2, firstLoads(TimelineKind.Connected))
        answer.complete(Unit)
    }
}

/** How long a test lets the view model and the pager do their work before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** How far down the screen a pull starts, as a share of its height. */
private const val SWIPE_START = 0.25f

/** How many posts a page of the fake server holds, as many as a real one. */
private const val PAGE_SIZE = 20
