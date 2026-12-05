package zone.thewired.droid.feature.thread

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostNavigation
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h1200dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThreadRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val went = mutableListOf<String>()
    private val opened = mutableListOf<String>()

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

    private fun show(thread: PostThread = ThreadFixtures.thread()) {
        session.timelines.thread = { Outcome.Success(thread) }
        showWithViewModel()
    }

    private fun showWithViewModel(isUriOpenable: Boolean = true) {
        val viewModel =
            ThreadViewModel(
                account = key.storageKey,
                postId = "3",
                sessions = SessionProvider { session },
                store =
                    PostStore(
                        sessions = SessionProvider { session },
                        scope = CoroutineScope(SupervisorJob()),
                        log = compose.log,
                    ),
                signals = RefreshSignals(compose.log),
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
                    ThreadRoute(
                        account = key.storageKey,
                        postId = "3",
                        navigation = navigation,
                        onBack = {},
                        viewModelFactory = viewModelFactory { initializer { viewModel } },
                    )
                }
            }
        }
    }

    private fun awaitText(text: String) {
        compose.waitUntilAtLeastOneExists(hasText(text, substring = true), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `shows the thread around the post`() {
        show()
        awaitText("Hello focus")
        compose.onNodeWithText("> thread").assertIsDisplayed()
        assertEquals(listOf("thread 3"), session.timelines.calls)
    }

    @Test
    fun `says why the thread failed and loads it again on retry`() {
        session.timelines.thread = { Outcome.Failure(SessionError.NotFound) }
        showWithViewModel()
        awaitText("couldn’t load: not found")
        session.timelines.thread = { Outcome.Success(ThreadFixtures.thread()) }
        compose.onNodeWithContentDescription("retry").performClick()
        awaitText("Hello focus")
        assertEquals(listOf("thread 3", "thread 3"), session.timelines.calls)
    }

    @Test
    fun `fetches the thread again when pulled down`() {
        show(ThreadFixtures.thread().copy(ancestors = emptyList()))
        awaitText("Hello focus")
        compose.onRoot().performTouchInput { swipeDown(startY = top + PULL_START, endY = bottom) }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { session.timelines.calls.size == 2 }
        assertEquals(listOf("thread 3", "thread 3"), session.timelines.calls)
    }

    @Test
    fun `opens the composer as a reply to the focus`() {
        show()
        awaitText("Hello focus")
        compose.onNodeWithContentDescription("reply 3").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("reply 3"), went)
    }

    @Test
    fun `opens the composer as a reply to a post of the thread`() {
        show()
        awaitText("Hello focus")
        compose.onNodeWithContentDescription("reply 4").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("reply 4"), went)
    }

    @Test
    fun `opens the thread of the post that was tapped`() {
        show()
        awaitText("Hello focus")
        compose.onNodeWithText("Hello reply 6").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("thread 6"), went)
    }

    @Test
    fun `opens the profile of an author`() {
        show()
        awaitText("Hello focus")
        // The list opens at the focus, which can leave the first avatar cut off above the screen.
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        compose.onAllNodesWithContentDescription("Lain").onFirst().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("profile 1"), went)
    }

    @Test
    fun `opens the media of a post`() {
        val withMedia = ThreadFixtures.post("3").copy(media = SampleData.post("3").media)
        show(ThreadFixtures.thread().copy(focus = withMedia))
        awaitText("Hello 3")
        compose.onNodeWithContentDescription("A sample picture").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("media 3 0"), went)
    }

    @Test
    fun `opens a hashtag of a post`() {
        val content = """<p>See <a href="https://x.example/tags/wired" rel="tag">#wired</a></p>"""
        show(ThreadFixtures.thread().copy(focus = ThreadFixtures.post("3", content)))
        awaitText("See")
        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("hashtag wired"), went)
    }

    @Test
    fun `opens a web address outside the app`() {
        val content = """<p>See <a href="https://x.example/p">page</a></p>"""
        show(ThreadFixtures.thread().copy(focus = ThreadFixtures.post("3", content)))
        awaitText("See")
        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { opened.isNotEmpty() }
        assertEquals(listOf("https://x.example/p"), opened)
    }

    @Test
    fun `says so when nothing can open a web address`() {
        val content = """<p>See <a href="https://x.example/p">page</a></p>"""
        val thread = ThreadFixtures.thread().copy(focus = ThreadFixtures.post("3", content))
        session.timelines.thread = { Outcome.Success(thread) }
        showWithViewModel(isUriOpenable = false)
        awaitText("See")
        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()
        compose.waitUntilAtLeastOneExists(hasText("nothing here can open that address"), timeoutMillis = WAIT_MILLIS)
        assertEquals(emptyList(), opened)
    }

    @Test
    fun `says so when a favourite fails`() {
        session.interactions.setFavourite = { _, _ -> Outcome.Failure(SessionError.NotFound) }
        show()
        awaitText("Hello focus")
        compose.onNodeWithContentDescription("favourite 103").performClick()
        compose.waitUntilAtLeastOneExists(hasText("that did not work: not found"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("that did not work: not found").assertIsDisplayed()
    }
}

/** How long a test lets the view model do its work on its own threads before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** How far below the top of the screen a pull starts, in pixels, to be clear of the heading. */
private const val PULL_START = 100f
