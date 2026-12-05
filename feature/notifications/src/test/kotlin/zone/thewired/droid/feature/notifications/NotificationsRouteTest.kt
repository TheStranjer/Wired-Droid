package zone.thewired.droid.feature.notifications

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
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
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.refresh.RefreshSignal
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.list.LocalTabReselections
import zone.thewired.droid.core.ui.post.PostNavigation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotificationsRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val went = mutableListOf<String>()
    private val opened = mutableListOf<String>()
    private var followRequestOpens = 0
    private val stream = MutableSharedFlow<StreamEvent>(extraBufferCapacity = 8)
    private val hubScope = CoroutineScope(SupervisorJob())
    private val signals = RefreshSignals(compose.log)
    private val reselections = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private val navigation =
        PostNavigation(
            onOpenThread = { went += "thread $it" },
            onOpenProfile = { went += "profile $it" },
            onOpenMedia = { postId, index -> went += "media $postId $index" },
            onReply = { went += "reply $it" },
            onQuote = { went += "quote $it" },
            onOpenEngagement = { postId, kind -> went += "engagement $postId $kind" },
            onOpenHashtag = { went += "hashtag $it" },
            onEdit = { went += "edit $it" },
        )

    @After
    fun tearDown() {
        hubScope.cancel()
    }

    private fun show(
        notifications: List<Notification>,
        isUriOpenable: Boolean = true,
        awaitedText: String,
    ) {
        session.notifications.notifications = { Outcome.Success(Page(notifications, next = null, previous = null)) }
        session.streaming.events = { stream }
        val sessions = SessionProvider { session }
        val hub = StreamHub(sessions = sessions, scope = hubScope)
        val viewModel =
            NotificationsViewModel(
                account = key.storageKey,
                sessions = sessions,
                hub = hub,
                unread = UnreadNotifications(sessions = sessions, hub = hub, log = compose.log),
                store = PostStore(sessions = sessions, scope = hubScope, log = compose.log),
                signals = signals,
                log = compose.log,
            )
        val uriHandler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    require(isUriOpenable) { "Nothing opens $uri" }
                    opened += uri
                }
            }
        compose.setContent {
            CompositionLocalProvider(
                LocalUriHandler provides uriHandler,
                LocalTabReselections provides reselections,
            ) {
                WiredTheme {
                    NotificationsRoute(
                        account = key.storageKey,
                        navigation = navigation,
                        viewModelFactory = viewModelFactory { initializer { viewModel } },
                        onOpenFollowRequests = { followRequestOpens++ },
                    )
                }
            }
        }
        compose.waitUntilAtLeastOneExists(hasText(awaitedText, substring = true), timeoutMillis = WAIT_MILLIS)
    }

    private fun mention(content: String = "<p>Hello notification 1</p>"): Notification =
        NotificationFixtures.notification(NotificationType.Mention, post = NotificationFixtures.post("1", content))

    /** How many pages of notifications were asked for. */
    private fun loadCount(): Int = session.notifications.calls.count { it.startsWith("notifications ") }

    /** Streams one new notification and waits for the button that offers it. */
    private fun offerNewNotification() {
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { stream.subscriptionCount.value > 0 }
        stream.tryEmit(StreamEvent.NewNotification(mention()))
        compose.waitUntilAtLeastOneExists(hasContentDescription("1 new"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `pulling to refresh clears the new notifications offer`() {
        show(listOf(mention()), awaitedText = "Iwakura mentioned you")
        offerNewNotification()
        val loads = loadCount()
        // The refresh stays under way, so the offer can only go because the refresh started.
        val answer = CompletableDeferred<Outcome<Page<Notification>>>()
        session.notifications.notifications = { answer.await() }
        compose.onRoot().performTouchInput { swipeDown(startY = height * SWIPE_START, endY = bottom) }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { loadCount() > loads }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            compose.onAllNodesWithContentDescription("1 new").fetchSemanticsNodes().isEmpty()
        }
        answer.complete(Outcome.Success(Page(listOf(mention()), next = null, previous = null)))
    }

    @Test
    fun `refreshes when the app comes back while at the top`() {
        show(listOf(mention()), awaitedText = "Iwakura mentioned you")
        compose.runOnIdle { signals.emit(RefreshSignal.Resumed(awayFor = 5.minutes)) }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { loadCount() == 2 }
    }

    /** Mentions of the posts 1 to [MANY_NOTIFICATIONS], in that order. */
    private fun manyMentions(): List<Notification> =
        (1..MANY_NOTIFICATIONS).map { number ->
            NotificationFixtures.notification(
                NotificationType.Mention,
                id = "n$number",
                post = NotificationFixtures.post("$number"),
            )
        }

    @Test
    fun `tapping the tab again goes to the newest and refreshes`() {
        show(manyMentions(), awaitedText = "Hello notification 1")
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(SCROLLED_INDEX)
        compose.onNodeWithText("Hello notification 1").assertDoesNotExist()
        compose.runOnIdle { reselections.tryEmit(Unit) }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { loadCount() == 2 }
        compose.waitUntilAtLeastOneExists(hasText("Hello notification 1"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Hello notification 1").assertIsDisplayed()
    }

    @Test
    fun `keeps the reader's place when scrolled`() {
        show(manyMentions(), awaitedText = "Hello notification 1")
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(SCROLLED_INDEX)
        compose.runOnIdle { signals.emit(RefreshSignal.Resumed(awayFor = 5.minutes)) }
        compose.waitForIdle()
        assertEquals(1, loadCount())
    }

    @Test
    fun `shows the notifications of the account`() {
        show(listOf(mention()), awaitedText = "Iwakura mentioned you")
        compose.onNodeWithText("Hello notification 1").assertIsDisplayed()
        assertEquals(listOf("notifications null", "markRead n-Mention"), session.notifications.calls)
    }

    /** Taps the "mentions" chip, once the session is known, and waits for its page to be asked for. */
    private fun chooseMentions() {
        compose.waitUntilAtLeastOneExists(hasContentDescription("mentions"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("mentions").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            session.notifications.calls.lastOrNull() == "notifications null types=Mention"
        }
    }

    @Test
    fun `shows only the kind chosen`() {
        show(listOf(mention()), awaitedText = "Iwakura mentioned you")
        chooseMentions()
        assertEquals("notifications null types=Mention", session.notifications.calls.last())
        compose.onNodeWithContentDescription("mentions").assertIsSelected()
    }

    @Test
    fun `opens the waiting requests from the follows filter`() {
        show(listOf(mention()), awaitedText = "Iwakura mentioned you")
        compose.waitUntilAtLeastOneExists(hasContentDescription("follows"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("follows").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(
            hasContentDescription("waiting follow requests"),
            timeoutMillis = WAIT_MILLIS,
        )
        compose.onNodeWithContentDescription("waiting follow requests").performClick()
        compose.runOnIdle { assertEquals(1, followRequestOpens) }
    }

    @Test
    fun `a new kind starts at the top`() {
        show(manyMentions(), awaitedText = "Hello notification 1")
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(SCROLLED_INDEX)
        compose.onNodeWithText("> notifications").assertDoesNotExist()
        chooseMentions()
        compose.waitUntilAtLeastOneExists(hasText("> notifications"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `opens the thread of the post of an excerpt`() {
        show(listOf(NotificationFixtures.notification(NotificationType.Boost)), awaitedText = "Iwakura boosted")
        compose.onNodeWithText("Hello notification 1").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("thread 1"), went)
    }

    @Test
    fun `opens the profile of the account that followed`() {
        val follow = NotificationFixtures.notification(NotificationType.Follow, post = null)
        show(listOf(follow), awaitedText = "Iwakura followed you")
        compose.onNodeWithText("Iwakura followed you").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("profile ${follow.account.id}"), went)
    }

    @Test
    fun `accepts a follow request from its row`() {
        session.notifications.authorizeFollowRequest = { Outcome.Success(Unit) }
        val request = NotificationFixtures.notification(NotificationType.FollowRequest, post = null)
        show(listOf(request), awaitedText = "Iwakura wants to follow you")
        compose.onNodeWithContentDescription("accept").performClick()
        val call = "authorizeFollowRequest ${request.account.id}"
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { call in session.notifications.calls }
        compose.waitUntilAtLeastOneExists(hasText("accepted"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("accepted").assertIsDisplayed()
    }

    @Test
    fun `offers the new notifications and loads them when the offer is tapped`() {
        show(listOf(mention()), awaitedText = "Iwakura mentioned you")
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { stream.subscriptionCount.value > 0 }
        stream.tryEmit(StreamEvent.NewNotification(mention()))
        compose.waitUntilAtLeastOneExists(hasContentDescription("1 new"), timeoutMillis = WAIT_MILLIS)
        val loads = session.notifications.calls.size
        compose.onNodeWithContentDescription("1 new").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { session.notifications.calls.size > loads }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            compose.onAllNodesWithContentDescription("1 new").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun `starts a reply to the post of a mention`() {
        show(listOf(mention()), awaitedText = "Iwakura mentioned you")
        compose.onNodeWithContentDescription("reply 1").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("reply 1"), went)
    }

    @Test
    fun `opens the profile of the author of a mention`() {
        show(listOf(mention()), awaitedText = "Iwakura mentioned you")
        compose.onNodeWithContentDescription("Lain").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("profile 1"), went)
    }

    @Test
    fun `opens the media of a mention`() {
        val withMedia = NotificationFixtures.post("1").copy(media = SampleData.post("1").media)
        val notification = NotificationFixtures.notification(NotificationType.Mention, post = withMedia)
        show(listOf(notification), awaitedText = "Iwakura mentioned you")
        compose.onNodeWithContentDescription("A sample picture").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("media 1 0"), went)
    }

    @Test
    fun `opens a hashtag of a mention`() {
        val content = """<p>See <a href="https://x.example/tags/wired" rel="tag">#wired</a></p>"""
        show(listOf(mention(content)), awaitedText = "See")
        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("hashtag wired"), went)
    }

    @Test
    fun `opens a web address outside the app`() {
        val content = """<p>See <a href="https://x.example/p">page</a></p>"""
        show(listOf(mention(content)), awaitedText = "See")
        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { opened.isNotEmpty() }
        assertEquals(listOf("https://x.example/p"), opened)
    }

    @Test
    fun `says so when nothing can open a web address`() {
        val content = """<p>See <a href="https://x.example/p">page</a></p>"""
        show(listOf(mention(content)), isUriOpenable = false, awaitedText = "See")
        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()
        compose.waitUntilAtLeastOneExists(hasText("nothing here can open that address"), timeoutMillis = WAIT_MILLIS)
        assertEquals(emptyList(), opened)
    }

    @Test
    fun `says so when a favourite fails`() {
        session.interactions.setFavourite = { _, _ -> Outcome.Failure(SessionError.NotFound) }
        show(listOf(mention()), awaitedText = "Iwakura mentioned you")
        compose.onNodeWithContentDescription("favourite 3").performClick()
        compose.waitUntilAtLeastOneExists(hasText("that did not work: not found"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("that did not work: not found").assertIsDisplayed()
    }
}

/** How long a test lets the view model and the pager do their work on their own threads before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** Where a pull starts, as a share of the screen's height: below the button for new notifications. */
private const val SWIPE_START = 0.25f

/** Enough notifications to fill the screen several times over. */
private const val MANY_NOTIFICATIONS = 30

/** The list index a reader who has scrolled away is at; the header is item 0, so notification n is item n. */
private const val SCROLLED_INDEX = 10
