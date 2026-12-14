package zone.thewired.droid.feature.timeline

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.Impression
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostNavigation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** How the timeline screen tells the view model what a learning reader is shown on Connected. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TimelineImpressionRouteTest {
    /** Draws the screen and reports what happened when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The account whose timeline is shown. */
    private val key = SampleData.accountKey()

    /** A session of a server with a Connected timeline. */
    private val session =
        FakeAccountSession(account = key, capabilities = Capabilities(setOf(Capability.ConnectedTimeline)))

    /** Where the hub and the store run. */
    private val hubScope = CoroutineScope(SupervisorJob())

    /** The time the screen measures with. */
    private val clock = TimelineFixtures.FakeClock()

    /** The impressions the server was sent, batch by batch. */
    private val sent = mutableListOf<List<Impression>>()

    /** The lifecycle of the screen, which a test can stop. */
    private val owner = TestOwner()

    /** Whether the timeline is on the screen. */
    private var isShown by mutableStateOf(true)

    /** The view model of the timeline that [show] put on screen. */
    private lateinit var shown: TimelineViewModel

    /** Has the server answer with one post, to a reader who lets it learn. */
    @Before
    fun setUp() {
        val stream = MutableSharedFlow<StreamEvent>()
        session.streaming.events = { stream }
        session.timelines.timeline = { _, _ ->
            Outcome.Success(Page(listOf(TimelineFixtures.post("1")), next = null, previous = null))
        }
        session.discovery.connectedPreferences = {
            Outcome.Success(ConnectedPreferences(consent = ConnectedConsent.Learning))
        }
        session.discovery.reportImpressions = { batch ->
            sent += batch
            Outcome.Success(batch.size)
        }
    }

    /** Stops the hub. */
    @After
    fun tearDown() {
        hubScope.cancel()
    }

    /** Shows the timeline [kind] and waits until its post is there and the reader's consent is known. */
    private fun show(kind: TimelineKind) {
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
                        markers = TimelineFixtures.markerSync(sessions, hubScope, compose.log),
                        connected = ConnectedPreferencesRepository(sessions = sessions, log = compose.log),
                        defaults = TimelineFixtures.FakeDefaultTimelines(),
                        clock = clock,
                        device = DeviceFixtures.feed(compose.log),
                        seen = DeviceFixtures.seenPosts(compose.log),
                    ),
                store = PostStore(sessions = sessions, scope = hubScope, log = compose.log),
                signals = RefreshSignals(compose.log),
                log = compose.log,
            )
        shown = viewModel
        compose.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                WiredTheme {
                    if (isShown) {
                        TimelineRoute(
                            account = key.storageKey,
                            kind = kind,
                            navigation = navigation(),
                            viewModelFactory = viewModelFactory { initializer { viewModel } },
                        )
                    }
                }
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("Hello timeline 1", substring = true), timeoutMillis = WAIT_MILLIS)
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            viewModel.state.value.connectedPreferences
                ?.consent == ConnectedConsent.Learning
        }
        compose.waitForIdle()
    }

    /** A navigation that goes nowhere: these tests never leave the screen by tapping. */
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

    /** Stops the screen's lifecycle, as when the app goes to the background. */
    private fun stopScreen() {
        compose.runOnIdle { owner.registry.currentState = Lifecycle.State.CREATED }
    }

    @Test
    fun `the list's layout reaches the impression tracker`() {
        show(TimelineKind.Connected)
        compose.runOnIdle { clock.advance(2.seconds) }
        stopScreen()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { sent.isNotEmpty() }
        assertEquals(listOf(listOf(Impression("1", 2000))), sent)
    }

    @Test
    fun `a post stops counting when the list leaves the screen`() {
        show(TimelineKind.Connected)
        compose.runOnIdle { clock.advance(2.seconds) }
        compose.runOnIdle { isShown = false }
        compose.onNodeWithText("Hello timeline 1").assertDoesNotExist()
        compose.runOnIdle {
            clock.advance(1.minutes)
            shown.onAppForeground(isInFront = false)
        }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { sent.isNotEmpty() }
        assertEquals(listOf(listOf(Impression("1", 2000))), sent)
    }

    @Test
    fun `posts of the timeline left are not measured while Connected loads`() {
        show(TimelineKind.Home)
        val answer = CompletableDeferred<Outcome<Page<Post>>>()
        session.timelines.timeline = { _, _ -> answer.await() }
        compose.runOnIdle { shown.selectKind(TimelineKind.Connected) }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "timeline Connected null" in session.timelines.calls }
        compose.waitForIdle()
        compose.runOnIdle { clock.advance(2.seconds) }
        stopScreen()
        compose.runOnIdle { assertEquals(emptyList(), sent) }
        answer.complete(Outcome.Success(Page(emptyList(), next = null, previous = null)))
    }

    /** A resumed lifecycle a test can move. */
    private class TestOwner : LifecycleOwner {
        /** Where the state of the lifecycle is set. */
        val registry = LifecycleRegistry(this)

        override val lifecycle: Lifecycle
            get() = registry

        init {
            registry.currentState = Lifecycle.State.RESUMED
        }
    }
}

/** How long a test lets the view model and the pager do their work on their own threads before it gives up. */
private const val WAIT_MILLIS = 10_000L
