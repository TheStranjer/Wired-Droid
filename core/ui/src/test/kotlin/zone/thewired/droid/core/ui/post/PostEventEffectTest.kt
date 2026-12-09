package zone.thewired.droid.core.ui.post

import android.app.Application
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests what [PostEventEffect] does with each kind of event. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PostEventEffectTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val events = Channel<PostNavigationEvent>(Channel.BUFFERED)
    private val snackbar = SnackbarHostState()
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

    private fun show(isUriOpenable: Boolean = true) {
        val flow = events.receiveAsFlow()
        val handler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    require(isUriOpenable) { "Nothing opens $uri" }
                    opened += uri
                }
            }
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                WiredTheme {
                    PostEventEffect(events = flow, navigation = navigation, snackbar = snackbar)
                    SnackbarHost(snackbar)
                }
            }
        }
    }

    private fun send(event: PostNavigationEvent) {
        events.trySend(event)
    }

    private fun awaitText(text: String) {
        compose.waitUntilAtLeastOneExists(hasText(text), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `carries out navigation events`() {
        show()
        send(PostNavigationEvent.OpenThread("7"))
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("thread 7"), went)
    }

    @Test
    fun `opens a web address`() {
        show()
        send(PostNavigationEvent.OpenUrl("https://x.example/p"))
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { opened.isNotEmpty() }
        assertEquals(listOf("https://x.example/p"), opened)
        compose.onNodeWithText("nothing here can open that address").assertDoesNotExist()
    }

    @Test
    fun `says so when nothing can open a web address`() {
        show(isUriOpenable = false)
        send(PostNavigationEvent.OpenUrl("https://x.example/p"))
        awaitText("nothing here can open that address")
    }

    @Test
    fun `refuses to save a file over plain http`() {
        show()
        send(PostNavigationEvent.SaveMedia(PostFixtures.media(1).single().copy(url = "http://x.test/a.png")))
        awaitText("couldn’t download this file")
        assertEquals(emptyList<String>(), went)
    }

    @Test
    fun `refuses to share a file over plain http`() {
        show()
        send(PostNavigationEvent.ShareMedia(PostFixtures.media(1).single().copy(url = "http://x.test/a.png")))
        awaitText("couldn’t download this file")
        assertEquals(emptyList<String>(), went)
    }

    @Test
    fun `media events that reach the fallback say nothing opens them`() {
        val resources = ApplicationProvider.getApplicationContext<Application>().resources
        val media = PostFixtures.media(1).single()
        listOf(PostNavigationEvent.SaveMedia(media), PostNavigationEvent.ShareMedia(media)).forEach {
            assertEquals("nothing here can open that address", resources.message(it))
        }
    }

    @Test
    fun `shows a notice`() {
        show()
        send(PostNavigationEvent.Notice(PostNotice.Deleted))
        awaitText("post deleted")
    }

    @Test
    fun `author muted`() {
        show()
        send(PostNavigationEvent.Notice(PostNotice.AuthorMuted))
        awaitText("author muted")
    }

    @Test
    fun `names the error that stopped an action`() {
        show()
        send(PostNavigationEvent.ShowError(SessionError.NotFound))
        awaitText("that did not work: not found")
        compose.runOnIdle { snackbar.currentSnackbarData?.dismiss() }
        send(PostNavigationEvent.ShowError(SessionError.Network("down")))
        awaitText("that did not work: network")
    }
}

/** How long a test waits for the effect to act before it gives up. */
private const val WAIT_MILLIS = 10_000L
