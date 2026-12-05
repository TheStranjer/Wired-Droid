package zone.thewired.droid.feature.search

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.post.PostNavigation
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SearchRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val post = SearchFixtures.post()
    private val went = mutableListOf<String>()
    private val opened = mutableListOf<String>()
    private val viewModel by lazy {
        SearchViewModel(
            account = key.storageKey,
            sessions = SessionProvider { session },
            store =
                PostStore(
                    sessions = SessionProvider { session },
                    scope = CoroutineScope(SupervisorJob()),
                    log = compose.log,
                ),
            log = compose.log,
        )
    }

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
                    SearchRoute(
                        account = key.storageKey,
                        navigation = navigation,
                        viewModelFactory = viewModelFactory { initializer { viewModel } },
                    )
                }
            }
        }
    }

    /** Takes [action] on the post as the screen would, once the screen is idle. */
    private fun act(action: PostAction) {
        compose.runOnIdle { viewModel.onPostAction(post, action) }
    }

    @Test
    fun `shows the empty field with its hint`() {
        show()
        compose.onNodeWithText("accounts, #tags, posts…").assertIsDisplayed()
    }

    @Test
    fun `keeps what is typed in the field`() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("cats")
        compose.onNodeWithText("cats").assertIsDisplayed()
        assertEquals("cats", viewModel.query.text.toString())
    }

    @Test
    fun `the search key searches at once`() {
        session.search.search = { Outcome.Success(SearchFixtures.nothing()) }
        show()
        compose.onNode(hasSetTextAction()).performTextInput("cats")
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.runOnIdle { assertEquals(listOf("search cats"), session.search.calls) }
    }

    @Test
    fun `sends the reader where the events say`() {
        show()
        act(PostAction.OpenThread)
        act(PostAction.Reply)
        act(PostAction.OpenAuthor(post.author))
        act(PostAction.OpenMedia(index = 1))
        act(PostAction.OpenLink(RichLink.Hashtag(name = "wired", url = "https://x.example/tags/wired")))
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.size == 5 }
        assertEquals(
            listOf(
                "thread ${post.id}",
                "reply ${post.id}",
                "profile ${post.author.id}",
                "media ${post.id} 1",
                "hashtag wired",
            ),
            went,
        )
    }

    @Test
    fun `opens a web address outside the app`() {
        show()
        act(PostAction.OpenLink(RichLink.Url(url = "https://x.example/p")))
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { opened.isNotEmpty() }
        assertEquals(listOf("https://x.example/p"), opened)
    }

    @Test
    fun `says so when nothing can open a web address`() {
        show(isUriOpenable = false)
        act(PostAction.OpenLink(RichLink.Url(url = "https://x.example/p")))
        compose.waitUntilAtLeastOneExists(hasText("nothing here can open that address"), timeoutMillis = WAIT_MILLIS)
        assertEquals(emptyList(), opened)
    }

    @Test
    fun `says so when a favourite fails`() {
        session.interactions.setFavourite = { _, _ -> Outcome.Failure(SessionError.NotFound) }
        show()
        act(PostAction.ToggleFavourite)
        compose.waitUntilAtLeastOneExists(hasText("that did not work: not found"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("that did not work: not found").assertIsDisplayed()
    }
}

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
