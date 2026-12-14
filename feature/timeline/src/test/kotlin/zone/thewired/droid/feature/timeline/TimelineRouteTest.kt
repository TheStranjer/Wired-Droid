package zone.thewired.droid.feature.timeline

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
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
import zone.thewired.droid.core.data.timeline.PlaceJump
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostNavigation
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TimelineRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private var session = FakeAccountSession(account = key)
    private val went = mutableListOf<String>()
    private val opened = mutableListOf<String>()
    private val stream = MutableSharedFlow<StreamEvent>(extraBufferCapacity = 8)
    private val hubScope = CoroutineScope(SupervisorJob())
    private val signals = RefreshSignals(compose.log)

    /** The timeline each account opens on. */
    private val defaults = TimelineFixtures.FakeDefaultTimelines()

    /** The view model of the timeline that [show] put on screen. */
    private lateinit var shown: TimelineViewModel

    /** What shares the reading place, and carries the jumps to it. */
    private val markers by lazy { TimelineFixtures.markerSync(SessionProvider { session }, hubScope, compose.log) }

    private val navigation =
        TimelineNavigation(
            post =
                PostNavigation(
                    onOpenThread = { went += "thread $it" },
                    onOpenProfile = { went += "profile $it" },
                    onOpenMedia = { postId, index -> went += "media $postId $index" },
                    onReply = { went += "compose $it" },
                    onQuote = { went += "quote $it" },
                    onOpenEngagement = { postId, kind -> went += "engagement $postId $kind" },
                    onOpenHashtag = { went += "hashtag $it" },
                    onEdit = { went += "edit $it" },
                ),
            onCompose = { went += "compose new" },
            onScrobble = { went += "scrobble" },
        )

    @After
    fun tearDown() {
        hubScope.cancel()
    }

    private fun show(
        posts: List<Post> = listOf(TimelineFixtures.post("1")),
        kind: TimelineKind = TimelineKind.Home,
        isUriOpenable: Boolean = true,
        awaitedText: String = "Hello timeline 1",
        setContent: (@Composable () -> Unit) -> Unit = { compose.setContent(it) },
        anchors: TimelineFixtures.RecordingTimelineAnchors = TimelineFixtures.RecordingTimelineAnchors(),
        startsOnDefault: Boolean = false,
    ) {
        session.timelines.timeline = { _, _ -> Outcome.Success(Page(posts, next = null, previous = null)) }
        session.streaming.events = { stream }
        val viewModel =
            TimelineViewModel(
                account = key.storageKey,
                initialKind = kind,
                sessions = SessionProvider { session },
                sources =
                    TimelineSources(
                        hub = StreamHub(sessions = SessionProvider { session }, scope = hubScope),
                        cache = TimelineFixtures.RecordingTimelineCache(),
                        anchors = anchors,
                        markers = markers,
                        connected = ConnectedPreferencesRepository(sessions = { session }, log = compose.log),
                        defaults = defaults,
                        clock = Clock.System,
                        device = DeviceFixtures.feed(compose.log),
                        seen = DeviceFixtures.seenPosts(compose.log),
                    ),
                store = PostStore(sessions = SessionProvider { session }, scope = hubScope, log = compose.log),
                signals = signals,
                log = compose.log,
            )
        shown = viewModel
        val uriHandler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    require(isUriOpenable) { "Nothing opens $uri" }
                    opened += uri
                }
            }
        setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                WiredTheme {
                    TimelineRoute(
                        account = key.storageKey,
                        kind = kind,
                        navigation = navigation,
                        viewModelFactory = viewModelFactory { initializer { viewModel } },
                        startsOnDefault = startsOnDefault,
                    )
                }
            }
        }
        compose.waitUntilAtLeastOneExists(hasText(awaitedText, substring = true), timeoutMillis = WAIT_MILLIS)
    }

    /** How many pages of the timeline were asked for. */
    private fun loadCount(): Int = session.timelines.calls.size

    @Test
    fun `pulling to refresh clears the new posts offer`() {
        show()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { stream.subscriptionCount.value > 0 }
        stream.tryEmit(StreamEvent.NewPost(TimelineKind.Home, TimelineFixtures.post("9")))
        compose.waitUntilAtLeastOneExists(hasContentDescription("1 new"), timeoutMillis = WAIT_MILLIS)
        val loads = loadCount()
        // The refresh stays under way, so the offer can only go because the refresh started.
        val answer = CompletableDeferred<Outcome<Page<Post>>>()
        session.timelines.timeline = { _, _ -> answer.await() }
        compose.onRoot().performTouchInput { swipeDown(startY = height * SWIPE_START, endY = bottom) }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { loadCount() > loads }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            compose.onAllNodesWithContentDescription("1 new").fetchSemanticsNodes().isEmpty()
        }
        answer.complete(Outcome.Success(Page(listOf(TimelineFixtures.post("1")), next = null, previous = null)))
    }

    @Test
    fun `refreshes when the app comes back while at the top`() {
        show()
        compose.runOnIdle { signals.emit(RefreshSignal.Resumed(awayFor = 3.minutes)) }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { loadCount() == 2 }
    }

    @Test
    fun `keeps the reader's place when the app comes back while scrolled`() {
        show(posts = (1..MANY_POSTS).map { TimelineFixtures.post("$it") })
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(SCROLLED_INDEX)
        compose.runOnIdle { signals.emit(RefreshSignal.Resumed(awayFor = 3.minutes)) }
        compose.waitForIdle()
        assertEquals(1, loadCount())
    }

    @Test
    fun `shows the posts of the timeline`() {
        show()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { session.timelines.calls.isNotEmpty() }
        compose.onNodeWithText("Hello timeline 1").assertIsDisplayed()
        compose.onNodeWithContentDescription("home").assertIsSelected()
    }

    @Test
    fun `saves the choice made in the consent dialog`() {
        session = FakeAccountSession(account = key, capabilities = Capabilities(setOf(Capability.ConnectedTimeline)))
        session.discovery.connectedPreferences = { Outcome.Success(ConnectedPreferences(consent = null)) }
        session.discovery.saveConnectedPreferences = { Outcome.Success(ConnectedPreferences(consent = it.consent)) }
        show(kind = TimelineKind.Connected)
        compose.waitUntilAtLeastOneExists(hasText("[save]"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("[save]").performClick()
        compose.waitUntilDoesNotExist(hasText("[save]"), timeoutMillis = WAIT_MILLIS)
        assertContains(session.discovery.calls, "saveConnectedPreferences")
    }

    @Test
    fun `later closes the consent dialog`() {
        session = FakeAccountSession(account = key, capabilities = Capabilities(setOf(Capability.ConnectedTimeline)))
        session.discovery.connectedPreferences = { Outcome.Success(ConnectedPreferences(consent = null)) }
        show(kind = TimelineKind.Connected)
        compose.waitUntilAtLeastOneExists(hasText("[later]"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("[later]").performClick()
        compose.waitUntilDoesNotExist(hasText("[later]"), timeoutMillis = WAIT_MILLIS)
        assertFalse("saveConnectedPreferences" in session.discovery.calls)
    }

    @Test
    fun `switches to the timeline that was tapped`() {
        show()
        compose.onNodeWithContentDescription("local").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "timeline Local null" in session.timelines.calls }
        compose.onNodeWithContentDescription("local").assertIsSelected()
    }

    @Test
    fun `starts the new timeline at the top after a switch`() {
        show(posts = (1..MANY_POSTS).map { TimelineFixtures.post("$it") })
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(SCROLLED_INDEX)
        // The header has scrolled off the screen, so the switch is asked of the view model.
        compose.runOnIdle { shown.selectKind(TimelineKind.Local) }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "timeline Local null" in session.timelines.calls }
        compose.waitUntilAtLeastOneExists(hasText("Hello timeline 1"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Hello timeline 1").assertIsDisplayed()
        compose.onNodeWithContentDescription("local").assertIsSelected()
    }

    @Test
    fun `keeps the place when the screen is restored`() {
        val restoration = StateRestorationTester(compose)
        show(
            posts = (1..MANY_POSTS).map { TimelineFixtures.post("$it") },
            setContent = { restoration.setContent(it) },
        )
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(SCROLLED_INDEX)
        restoration.emulateSavedInstanceStateRestore()
        compose.waitUntilAtLeastOneExists(hasText("Hello timeline $SCROLLED_INDEX"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Hello timeline $SCROLLED_INDEX").assertIsDisplayed()
        compose.onNodeWithContentDescription("home").assertDoesNotExist()
    }

    @Test
    fun `reopens the home timeline at the saved post`() {
        show(
            posts = (1..MANY_POSTS).map { TimelineFixtures.post("$it") },
            awaitedText = "Hello timeline $SAVED_POST",
            anchors = TimelineFixtures.RecordingTimelineAnchors(saved = "$SAVED_POST"),
        )
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            compose.onAllNodesWithContentDescription("home").fetchSemanticsNodes().isEmpty()
        }
        compose.onNodeWithText("Hello timeline $SAVED_POST").assertIsDisplayed()
    }

    @Test
    fun `says so when the saved place is too far back`() {
        show(anchors = TimelineFixtures.RecordingTimelineAnchors(saved = "$SAVED_POST"))
        val message = "Your place is further back than the last 200 posts."
        compose.waitUntilAtLeastOneExists(hasText(message), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText(message).assertIsDisplayed()
    }

    @Test
    fun `keeps the shown timeline when the screen is restored`() {
        val restoration = StateRestorationTester(compose)
        show(setContent = { restoration.setContent(it) })
        compose.onNodeWithContentDescription("local").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "timeline Local null" in session.timelines.calls }
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithContentDescription("local").assertIsSelected()
    }

    @Test
    fun `the home screen opens on the default timeline once`() {
        defaults.choice = DefaultTimeline.Local
        val restoration = StateRestorationTester(compose)
        show(setContent = { restoration.setContent(it) }, startsOnDefault = true)
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "timeline Local null" in session.timelines.calls }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { defaults.syncs.isNotEmpty() }
        compose.onNodeWithContentDescription("local").assertIsSelected()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("local").assertIsSelected()
        assertEquals(listOf(key), defaults.syncs)
    }

    @Test
    fun `a screen not asked to open a default stays on its timeline`() {
        defaults.choice = DefaultTimeline.Local
        show()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("home").assertIsSelected()
        assertEquals(emptyList(), defaults.syncs)
    }

    /** Waits for the lists to be asked for a second time, and checks that it was only that often. */
    private fun waitForSecondListLoad() {
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { session.lists.calls.size > 1 }
        assertEquals(listOf("lists", "lists"), session.lists.calls)
    }

    @Test
    fun `loads the lists again when the screen comes back`() {
        val owner = TestOwner()
        show(
            setContent = { content ->
                compose.setContent { CompositionLocalProvider(LocalLifecycleOwner provides owner) { content() } }
            },
        )
        compose.waitForIdle()
        assertEquals(listOf("lists"), session.lists.calls)
        compose.runOnIdle { owner.registry.currentState = Lifecycle.State.CREATED }
        compose.runOnIdle { owner.registry.currentState = Lifecycle.State.RESUMED }
        waitForSecondListLoad()
    }

    @Test
    fun `loads the lists again when it comes back into the composition`() {
        var isShown by mutableStateOf(true)
        show(
            setContent = { content ->
                compose.setContent {
                    val holder = rememberSaveableStateHolder()
                    if (isShown) holder.SaveableStateProvider("timeline") { content() }
                }
            },
        )
        // Each change is made on the UI thread and checked, so the screen has really left and come back:
        // waiting for the calls alone looks at no node, and nothing would compose the screen again.
        compose.runOnIdle { isShown = false }
        compose.onNodeWithText("Hello timeline 1").assertDoesNotExist()
        compose.runOnIdle { isShown = true }
        compose.waitUntilAtLeastOneExists(hasText("Hello timeline 1"), timeoutMillis = WAIT_MILLIS)
        waitForSecondListLoad()
    }

    @Test
    fun `shows the hashtag timeline under its tag`() {
        show(kind = TimelineKind.Hashtag("wired"))
        compose.onNodeWithText("> #wired").assertIsDisplayed()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { session.timelines.calls.isNotEmpty() }
        assertEquals(listOf("timeline Hashtag(name=wired) null"), session.timelines.calls)
    }

    @Test
    fun `opens the thread of the post that was tapped`() {
        show()
        compose.onNodeWithText("Hello timeline 1").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("thread 1"), went)
    }

    @Test
    fun `opens the composer for a reply and for a new post`() {
        show()
        compose.onNodeWithContentDescription("reply 1").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        compose.onNodeWithContentDescription("post").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.size == 2 }
        assertEquals(listOf("compose 1", "compose new"), went)
    }

    @Test
    fun `opens the scrobble form from a long press on the pencil`() {
        session = FakeAccountSession(account = key, capabilities = Capabilities(setOf(Capability.Scrobbles)))
        show()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            compose
                .onNodeWithContentDescription("post")
                .fetchSemanticsNode()
                .config
                .contains(SemanticsActions.OnLongClick)
        }
        compose.onNodeWithContentDescription("post").performTouchInput { longClick() }
        compose.onNodeWithText("scrobble").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("scrobble"), went)
    }

    @Test
    fun `opens the profile of the author`() {
        show()
        compose.onNodeWithContentDescription("Lain").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("profile 1"), went)
    }

    @Test
    fun `opens the media of a post`() {
        val withMedia = TimelineFixtures.post("1").copy(media = SampleData.post("1").media)
        show(posts = listOf(withMedia))
        compose.onNodeWithContentDescription("A sample picture").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("media 1 0"), went)
    }

    @Test
    fun `opens a hashtag of a post`() {
        val content = """<p>See <a href="https://x.example/tags/wired" rel="tag">#wired</a></p>"""
        show(posts = listOf(TimelineFixtures.post("1", content)), awaitedText = "See")
        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("hashtag wired"), went)
    }

    @Test
    fun `opens a web address outside the app`() {
        val content = """<p>See <a href="https://x.example/p">page</a></p>"""
        show(posts = listOf(TimelineFixtures.post("1", content)), awaitedText = "See")
        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { opened.isNotEmpty() }
        assertEquals(listOf("https://x.example/p"), opened)
    }

    @Test
    fun `says so when nothing can open a web address`() {
        show(
            posts = listOf(TimelineFixtures.post("1", """<p>See <a href="https://x.example/p">page</a></p>""")),
            isUriOpenable = false,
            awaitedText = "See",
        )
        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()
        compose.waitUntilAtLeastOneExists(hasText("nothing here can open that address"), timeoutMillis = WAIT_MILLIS)
        assertEquals(emptyList(), opened)
    }

    @Test
    fun `says so when a favourite fails`() {
        session.interactions.setFavourite = { _, _ -> Outcome.Failure(SessionError.NotFound) }
        show()
        compose.onNodeWithContentDescription("favourite 3").performClick()
        compose.waitUntilAtLeastOneExists(hasText("that did not work: not found"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("that did not work: not found").assertIsDisplayed()
    }

    @Test
    fun `offers the new posts and loads them when the offer is tapped`() {
        show()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { stream.subscriptionCount.value > 0 }
        stream.tryEmit(StreamEvent.NewPost(TimelineKind.Home, TimelineFixtures.post("9")))
        compose.waitUntilAtLeastOneExists(hasContentDescription("1 new"), timeoutMillis = WAIT_MILLIS)
        val loads = session.timelines.calls.size
        compose.onNodeWithContentDescription("1 new").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { session.timelines.calls.size > loads }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            compose.onAllNodesWithContentDescription("1 new").fetchSemanticsNodes().isEmpty()
        }
    }

    /** Asks the shown screen to go to the post [SAVED_POST], and waits until it is there. */
    private fun jumpToSavedPost() {
        compose.runOnIdle {
            markers.jumps.request(PlaceJump(account = key, entryId = "$SAVED_POST", version = 2))
        }
        // Waits on the screen, not the state: only looking at nodes lets the screen take in a new list's pages.
        compose.waitUntilAtLeastOneExists(hasText("Hello timeline $SAVED_POST"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Hello timeline $SAVED_POST").assertIsDisplayed()
        compose.runOnIdle { assertNull(shown.state.value.restoreKey) }
    }

    @Test
    fun `goes to a place read elsewhere while it is shown`() {
        show(posts = (1..MANY_POSTS).map { TimelineFixtures.post("$it") })
        jumpToSavedPost()
    }

    @Test
    fun `shows home and goes to the place when another timeline was shown`() {
        show(posts = (1..MANY_POSTS).map { TimelineFixtures.post("$it") })
        compose.onNodeWithContentDescription("local").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "timeline Local null" in session.timelines.calls }
        jumpToSavedPost()
        assertEquals(TimelineKind.Home, shown.state.value.kind)
    }

    /** A resumed lifecycle a test can move. */
    private class TestOwner : LifecycleOwner {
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

/** How far down the screen a pull starts, as a share of its height: below the offer of new posts. */
private const val SWIPE_START = 0.25f

/** Enough posts to fill several screens. */
private const val MANY_POSTS = 30

/** A row far enough down that the header is off the screen. */
private const val SCROLLED_INDEX = 10

/** The post the reader was at when they left the home timeline. */
private const val SAVED_POST = 15
