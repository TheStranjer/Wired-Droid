package zone.thewired.droid.feature.notifications

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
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
import zone.thewired.droid.core.ui.post.PostNavigation
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotificationsRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val went = mutableListOf<String>()
    private val opened = mutableListOf<String>()
    private val stream = MutableSharedFlow<StreamEvent>(extraBufferCapacity = 8)
    private val hubScope = CoroutineScope(SupervisorJob())

    private val navigation =
        PostNavigation(
            onOpenThread = { went += "thread $it" },
            onOpenProfile = { went += "profile $it" },
            onOpenMedia = { postId, index -> went += "media $postId $index" },
            onReply = { went += "reply $it" },
            onQuote = { went += "quote $it" },
            onOpenEngagement = { postId, kind -> went += "engagement $postId $kind" },
            onOpenHashtag = { went += "hashtag $it" },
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
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                WiredTheme {
                    NotificationsRoute(
                        account = key.storageKey,
                        navigation = navigation,
                        viewModelFactory = viewModelFactory { initializer { viewModel } },
                    )
                }
            }
        }
        compose.waitUntilAtLeastOneExists(hasText(awaitedText, substring = true), timeoutMillis = WAIT_MILLIS)
    }

    private fun mention(content: String = "<p>Hello notification 1</p>"): Notification =
        NotificationFixtures.notification(NotificationType.Mention, post = NotificationFixtures.post("1", content))

    @Test
    fun `shows the notifications of the account`() {
        show(listOf(mention()), awaitedText = "Iwakura mentioned you")
        compose.onNodeWithText("Hello notification 1").assertIsDisplayed()
        assertEquals(listOf("notifications null", "markRead n-Mention"), session.notifications.calls)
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
