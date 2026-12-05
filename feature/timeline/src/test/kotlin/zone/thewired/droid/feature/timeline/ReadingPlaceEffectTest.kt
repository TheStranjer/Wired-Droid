package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The size of each row, large enough that the list has to scroll. */
private val ROW_SIZE = 100.dp

/** Enough posts to fill several screens; their keys are `0` to `29`. */
private val THIRTY_POSTS = List(30) { TimelineFixtures.post("$it") }

/** How many posts each page of the paged list holds. */
private const val PAGE = 10

/** The id of the newest post of the paged list; each older one is one less. */
private const val NEWEST = 999

/** How long a test lets the pager load before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** How the effect brings back the saved post and reports the one at the top of a list under a header. */
@RunWith(AndroidJUnit4::class)
class ReadingPlaceEffectTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val listState = LazyListState()

    /** One entry per end of a search: whether it said the place was too far back. */
    private val restores = mutableListOf<Boolean>()
    private val reported = mutableListOf<String?>()

    /** The pages of the paged list that were asked for. */
    private val fetched = mutableListOf<Int>()

    /** Shows a header and [posts], and the effect asked for [saved]; like the screen, it forgets it once restored. */
    private fun show(
        saved: String?,
        posts: List<Post> = THIRTY_POSTS,
        refresh: LoadState = LoadState.NotLoading(endOfPaginationReached = false),
        isNewestLoaded: Boolean = true,
        isSavedCopy: Boolean = false,
    ) {
        val done = LoadState.NotLoading(endOfPaginationReached = true)
        val prepend = LoadState.NotLoading(endOfPaginationReached = isNewestLoaded)
        val states = LoadStates(refresh = refresh, prepend = prepend, append = done)
        val data =
            if (isSavedCopy) PagingData.from(posts, states, states) else PagingData.from(posts, states)
        showList(saved = saved, data = flowOf(data))
    }

    /** Shows a header and the list [data], and the effect asked for [saved]. */
    private fun showList(
        saved: String?,
        data: Flow<PagingData<Post>>,
    ) {
        var restoreKey by mutableStateOf(saved)
        compose.setContent {
            val items = data.collectAsLazyPagingItems()
            LazyColumn(state = listState) {
                item { Box(Modifier.size(ROW_SIZE)) }
                items(count = items.itemCount, key = items.itemKey { it.timelineKey }) { index ->
                    // Reading the item, as the real list does, is what tells the pager where the reader is.
                    if (items[index] != null) Box(Modifier.size(ROW_SIZE))
                }
            }
            ReadingPlaceEffect(
                restoreKey = restoreKey,
                posts = items,
                listState = listState,
                onRestore = { isTooFarBack ->
                    restores += isTooFarBack
                    restoreKey = null
                },
                onTopPost = { reported += it },
            )
        }
        compose.waitForIdle()
    }

    /** A list paged from a server whose older pages beyond the first fail when [isFailing]. */
    private fun paged(isFailing: Boolean = false): Flow<PagingData<Post>> =
        sessionPager(pageSize = PAGE) { cursor ->
            val page = cursor?.run { value.toInt() } ?: 0
            fetched += page
            if (isFailing && page > 0) {
                Outcome.Failure(SessionError.NotFound)
            } else {
                val posts = List(PAGE) { TimelineFixtures.post("${NEWEST - page * PAGE - it}") }
                Outcome.Success(Page(posts, next = Cursor("${page + 1}"), previous = null))
            }
        }.flow

    @Test
    fun `brings the saved post to the top`() {
        show(saved = "15")
        compose.runOnIdle {
            assertEquals(16, listState.firstVisibleItemIndex)
            assertEquals(listOf(false), restores)
        }
    }

    @Test
    fun `gives up when the saved post is not there`() {
        show(saved = "gone")
        compose.runOnIdle {
            assertEquals(0, listState.firstVisibleItemIndex)
            assertEquals(listOf(true), restores)
        }
    }

    @Test
    fun `pages older until the saved post is there`() {
        // The sixth page is the fifth older one.
        val saved = NEWEST - 5 * PAGE - 2
        showList(saved = "$saved", data = paged())
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { restores.isNotEmpty() }
        compose.runOnIdle {
            assertEquals(listOf(false), restores)
            assertEquals(NEWEST - saved + 1, listState.firstVisibleItemIndex)
        }
    }

    @Test
    fun `gives up on a place further back than the pages it may load`() {
        showList(saved = "100", data = paged())
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { restores.isNotEmpty() }
        compose.runOnIdle {
            assertEquals(listOf(true), restores)
            assertEquals(0, listState.firstVisibleItemIndex)
            assertTrue(fetched.size < 2 * PAGE, "fetched $fetched")
        }
    }

    @Test
    fun `gives up quietly when an older page fails`() {
        showList(saved = "100", data = paged(isFailing = true))
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { restores.isNotEmpty() }
        compose.runOnIdle { assertEquals(listOf(false), restores) }
    }

    @Test
    fun `waits for the newer posts while they are not all loaded`() {
        show(saved = "gone", isNewestLoaded = false)
        compose.runOnIdle { assertEquals(emptyList(), restores) }
    }

    @Test
    fun `asks a saved copy to catch up before giving up on a newer post`() {
        show(saved = "999", isSavedCopy = true)
        // These posts never change, so the search is still waiting for the server's answer.
        compose.runOnIdle { assertEquals(emptyList(), restores) }
    }

    @Test
    fun `waits while nothing has loaded`() {
        show(saved = "15", posts = emptyList(), refresh = LoadState.Loading)
        compose.runOnIdle { assertEquals(emptyList(), restores) }
    }

    @Test
    fun `does nothing without a saved post`() {
        show(saved = null)
        compose.runOnIdle { assertEquals(emptyList(), restores) }
    }

    @Test
    fun `reports the post at the top as the list scrolls`() {
        show(saved = null)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(11)
        compose.runOnIdle { assertEquals("10", reported.last()) }
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        compose.runOnIdle { assertNull(reported.last()) }
    }
}
