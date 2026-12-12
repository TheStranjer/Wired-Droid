package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.list.LocalTabReselections
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PostListTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val actions = mutableListOf<Pair<String, PostAction>>()

    private val first = PostFixtures.post().copy(id = "p1", content = "<p>First body</p>")
    private val second = PostFixtures.post().copy(id = "p2", content = "<p>Second body</p>")

    private val headerContent: @Composable () -> Unit = { Text("the header") }

    private val footerContent: @Composable () -> Unit = { Text("the footer", Modifier.testTag("footer")) }

    private fun show(
        data: PagingData<Post>,
        isHeaderShown: Boolean = false,
        isFooterShown: Boolean = false,
        contentPadding: PaddingValues = PaddingValues(),
        filterContext: FilterContext? = null,
        emptyText: String? = null,
    ) {
        compose.setContent {
            val posts = flowOf(data).collectAsLazyPagingItems()
            WiredTheme {
                PostList(
                    posts = posts,
                    now = PostFixtures.now,
                    onAction = { post, action -> actions += post.id to action },
                    modifier = Modifier.testTag("list"),
                    header = headerContent.takeIf { isHeaderShown },
                    footer = footerContent.takeIf { isFooterShown },
                    contentPadding = contentPadding,
                    filterContext = filterContext,
                    emptyText = emptyText,
                )
            }
        }
    }

    private fun states(
        refresh: LoadState = LoadState.NotLoading(endOfPaginationReached = false),
        append: LoadState = LoadState.NotLoading(endOfPaginationReached = true),
    ): LoadStates =
        LoadStates(
            refresh = refresh,
            prepend = LoadState.NotLoading(endOfPaginationReached = true),
            append = append,
        )

    @Test
    fun `shows every post`() {
        show(PagingData.from(listOf(first, second), states()))
        compose.onNodeWithText("First body").assertIsDisplayed()
        compose.onNodeWithText("Second body").assertIsDisplayed()
    }

    @Test
    fun `passes the filter context to its cards`() {
        val hidden = first.copy(filters = listOf(PostFixtures.filter(FilterAction.Hide)))
        show(PagingData.from(listOf(hidden, second), states()), filterContext = FilterContext.Home)
        compose.onNodeWithText("First body").assertDoesNotExist()
        compose.onNodeWithText("Second body").assertIsDisplayed()
    }

    @Test
    fun `shows the header above the posts`() {
        show(PagingData.from(listOf(first), states()), isHeaderShown = true)
        compose.onNodeWithText("the header").assertIsDisplayed()
        compose.onNodeWithText("First body").assertIsDisplayed()
    }

    @Test
    fun `shows the footer below the posts`() {
        show(PagingData.from(listOf(first), states()), isFooterShown = true)
        compose.onNodeWithText("First body").assertIsDisplayed()
        compose.onNodeWithText("the footer").assertIsDisplayed()
    }

    @Test
    fun `leaves the content padding below the last row at the end of the list`() {
        val posts = List(MANY_POSTS) { first.copy(id = "p$it") }
        show(
            PagingData.from(posts, states()),
            isFooterShown = true,
            contentPadding = PaddingValues(bottom = 80.dp),
        )
        // The closing row follows the posts, so asking for it at the top scrolls as far as the list goes.
        compose.onNodeWithTag("list").performScrollToIndex(MANY_POSTS)
        val list = compose.onNodeWithTag("list").getUnclippedBoundsInRoot()
        val footer = compose.onNodeWithTag("footer").getUnclippedBoundsInRoot()
        assertTrue(footer.bottom <= list.bottom - 80.dp, "footer ${footer.bottom} list ${list.bottom}")
    }

    @Test
    fun `reports an action together with its post`() {
        show(PagingData.from(listOf(first, second), states()))
        compose.onNodeWithText("Second body").performClick()
        assertEquals<List<Pair<String, PostAction>>>(listOf("p2" to PostAction.OpenThread), actions)
    }

    @Test
    fun `shows a message for a list with nothing in it`() {
        show(PagingData.from(emptyList(), states()))
        compose.onNodeWithText("nothing here yet").assertIsDisplayed()
    }

    @Test
    fun `an empty list can say its own empty text`() {
        show(PagingData.from(emptyList(), states()), emptyText = "everyone is connected.")
        compose.onNodeWithText("everyone is connected.").assertIsDisplayed()
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
    }

    @Test
    fun `shows the error and a retry button when the first load failed`() {
        val error = LoadState.Error(SessionErrorException(SessionError.NotFound))
        show(PagingData.from(emptyList(), states(refresh = error)))
        compose.onNodeWithText("couldn’t load: not found").assertIsDisplayed()
        compose.onNodeWithContentDescription("retry").assertIsDisplayed()
    }

    @Test
    fun `calls a failure that is no session error a network problem`() {
        val error = LoadState.Error(IllegalStateException())
        show(PagingData.from(emptyList(), states(refresh = error)))
        compose.onNodeWithText("couldn’t load: network").assertIsDisplayed()
    }

    @Test
    fun `shows a progress bar while the next page loads`() {
        show(PagingData.from(listOf(first), states(append = LoadState.Loading)))
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).assertIsDisplayed()
    }

    @Test
    fun `shows a retry button when the next page failed`() {
        val error = LoadState.Error(SessionErrorException(SessionError.Unauthorized))
        show(PagingData.from(listOf(first), states(append = error)))
        compose.onNodeWithText("First body").assertIsDisplayed()
        compose.onNodeWithContentDescription("retry").assertIsDisplayed()
    }

    @Test
    fun `loads again when retry is pressed after a failed first load`() {
        var isFailing = true
        val pager =
            sessionPager<Post> {
                if (isFailing) {
                    Outcome.Failure(SessionError.NotFound)
                } else {
                    Outcome.Success(Page(items = listOf(first), next = null, previous = null))
                }
            }
        compose.setContent {
            val posts = pager.flow.collectAsLazyPagingItems()
            WiredTheme { PostList(posts = posts, now = PostFixtures.now, onAction = { _, _ -> }) }
        }
        compose.waitUntilExactlyOneExists(hasText("couldn’t load: not found"), timeoutMillis = WAIT_MILLIS)
        isFailing = false
        compose.onNodeWithContentDescription("retry").performClick()
        compose.waitUntilExactlyOneExists(hasText("First body"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `shows a failed refresh above the posts that stay`() {
        val error = LoadState.Error(SessionErrorException(SessionError.NotFound))
        show(PagingData.from(listOf(first), states(refresh = error)))
        compose.onNodeWithText("couldn’t refresh: not found").assertIsDisplayed()
        compose.onNodeWithText("First body").assertIsDisplayed()
        val banner = compose.onNodeWithText("couldn’t refresh: not found").getUnclippedBoundsInRoot()
        val post = compose.onNodeWithText("First body").getUnclippedBoundsInRoot()
        assertTrue(banner.top < post.top, "banner ${banner.top} post ${post.top}")
    }

    @Test
    fun `leaves the refresh banner out when the caller says so itself`() {
        val error = LoadState.Error(SessionErrorException(SessionError.NotFound))
        val data = PagingData.from(listOf(first), states(refresh = error))
        compose.setContent {
            val posts = flowOf(data).collectAsLazyPagingItems()
            WiredTheme {
                PostList(posts = posts, now = PostFixtures.now, onAction = { _, _ -> }, isRefreshBannerShown = false)
            }
        }
        compose.onNodeWithText("First body").assertIsDisplayed()
        compose.onNodeWithText("couldn’t refresh: not found").assertDoesNotExist()
    }

    @Test
    fun `shows no refresh banner without posts`() {
        val error = LoadState.Error(SessionErrorException(SessionError.NotFound))
        show(PagingData.from(emptyList(), states(refresh = error)))
        compose.onNodeWithText("couldn’t load: not found").assertIsDisplayed()
        compose.onNodeWithText("couldn’t refresh: not found").assertDoesNotExist()
    }

    @Test
    fun `retries a failed refresh from the banner`() {
        var isFailing = false
        val pager =
            sessionPager<Post> {
                if (isFailing) {
                    Outcome.Failure(SessionError.NotFound)
                } else {
                    Outcome.Success(Page(items = listOf(first), next = null, previous = null))
                }
            }
        lateinit var posts: LazyPagingItems<Post>
        compose.setContent {
            posts = pager.flow.collectAsLazyPagingItems()
            WiredTheme { PostList(posts = posts, now = PostFixtures.now, onAction = { _, _ -> }) }
        }
        compose.waitUntilExactlyOneExists(hasText("First body"), timeoutMillis = WAIT_MILLIS)
        isFailing = true
        compose.runOnIdle { posts.refresh() }
        compose.waitUntilExactlyOneExists(hasText("couldn’t refresh: not found"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("couldn’t refresh: not found").assertIsDisplayed()
        isFailing = false
        compose.onNodeWithContentDescription("retry").performClick()
        compose.waitUntilDoesNotExist(hasText("couldn’t refresh: not found"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("First body").assertIsDisplayed()
    }

    @Test
    fun `shows a progress bar while the first page loads`() {
        show(PagingData.from(emptyList(), states(refresh = LoadState.Loading)))
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).assertIsDisplayed()
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
    }

    @Test
    fun `goes to the top and refreshes when its tab is tapped again`() {
        var loads = 0
        val many = List(MANY_POSTS) { first.copy(id = "p$it", content = "<p>Body $it</p>") }
        val pager =
            sessionPager<Post> {
                loads++
                Outcome.Success(Page(items = many, next = null, previous = null))
            }
        val reselections = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        compose.setContent {
            val posts = pager.flow.collectAsLazyPagingItems()
            CompositionLocalProvider(LocalTabReselections provides reselections) {
                WiredTheme {
                    PostList(
                        posts = posts,
                        now = PostFixtures.now,
                        onAction = { _, _ -> },
                        modifier = Modifier.testTag("list"),
                    )
                }
            }
        }
        compose.waitUntilExactlyOneExists(hasText("Body 0"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithTag("list").performScrollToIndex(MANY_POSTS - 1)
        compose.onNodeWithText("Body 0").assertDoesNotExist()
        compose.runOnIdle { reselections.tryEmit(Unit) }
        // Paging delivers through the main looper, which waiting on a plain counter never runs by itself.
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            compose.waitForIdle()
            loads == 2
        }
        compose.waitUntilExactlyOneExists(hasText("Body 0"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Body 0").assertIsDisplayed()
    }
}

/** Enough posts that the list is longer than the screen and has to scroll. */
private const val MANY_POSTS = 30

/** How long a test lets the pager load on its own thread before it gives up. */
private const val WAIT_MILLIS = 10_000L
