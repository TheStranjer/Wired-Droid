package zone.thewired.droid.feature.timeline

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TimelineRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val went = mutableListOf<String>()
    private val opened = mutableListOf<String>()

    private val navigation =
        TimelineNavigation(
            onOpenThread = { went += "thread $it" },
            onOpenProfile = { went += "profile $it" },
            onOpenMedia = { postId, index -> went += "media $postId $index" },
            onCompose = { went += "compose ${it ?: "new"}" },
            onOpenHashtag = { went += "hashtag $it" },
        )

    private fun show(
        posts: List<Post> = listOf(TimelineFixtures.post("1")),
        kind: TimelineKind = TimelineKind.Home,
        isUriOpenable: Boolean = true,
        awaitedText: String = "Hello timeline 1",
    ) {
        session.timelines.timeline = { _, _ -> Outcome.Success(Page(posts, next = null, previous = null)) }
        val viewModel =
            TimelineViewModel(account = key.storageKey, initialKind = kind, sessions = SessionProvider { session })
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
                    TimelineRoute(
                        account = key.storageKey,
                        kind = kind,
                        navigation = navigation,
                        viewModelFactory = viewModelFactory { initializer { viewModel } },
                    )
                }
            }
        }
        compose.waitUntilAtLeastOneExists(hasText(awaitedText, substring = true), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `shows the posts of the timeline`() {
        show()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { session.timelines.calls.isNotEmpty() }
        compose.onNodeWithText("Hello timeline 1").assertIsDisplayed()
        compose.onNodeWithContentDescription("home").assertIsSelected()
    }

    @Test
    fun `switches to the timeline that was tapped`() {
        show()
        compose.onNodeWithContentDescription("local").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "timeline Local null" in session.timelines.calls }
        compose.onNodeWithContentDescription("local").assertIsSelected()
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
        compose.waitUntilAtLeastOneExists(hasText("that did not work"), timeoutMillis = WAIT_MILLIS)
        assertEquals(emptyList(), opened)
    }

    @Test
    fun `says so when a favourite fails`() {
        session.interactions.setFavourite = { _, _ -> Outcome.Failure(SessionError.NotFound) }
        show()
        compose.onNodeWithContentDescription("fav 3").performClick()
        compose.waitUntilAtLeastOneExists(hasText("that did not work"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("that did not work").assertIsDisplayed()
    }
}

/** How long a test lets the view model and the pager do their work on their own threads before it gives up. */
private const val WAIT_MILLIS = 10_000L
