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
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.model.Post
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The size of each row, large enough that the list has to scroll. */
private val ROW_SIZE = 100.dp

/** Enough posts to fill several screens; their keys are `0` to `29`. */
private val THIRTY_POSTS = List(30) { TimelineFixtures.post("$it") }

/** How the effect brings back the saved post and reports the one at the top of a list under a header. */
@RunWith(AndroidJUnit4::class)
class ReadingPlaceEffectTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val listState = LazyListState()
    private var restores = 0
    private val reported = mutableListOf<String?>()

    /** Shows a header and [posts], and the effect asked for [saved]; like the screen, it forgets it once restored. */
    private fun show(
        saved: String?,
        posts: List<Post> = THIRTY_POSTS,
        refresh: LoadState = LoadState.NotLoading(endOfPaginationReached = false),
    ) {
        val done = LoadState.NotLoading(endOfPaginationReached = true)
        val states = LoadStates(refresh = refresh, prepend = done, append = done)
        val data = flowOf(PagingData.from(posts, states))
        var restoreKey by mutableStateOf(saved)
        compose.setContent {
            val items = data.collectAsLazyPagingItems()
            LazyColumn(state = listState) {
                item { Box(Modifier.size(ROW_SIZE)) }
                items(count = items.itemCount, key = items.itemKey { it.timelineKey }) { Box(Modifier.size(ROW_SIZE)) }
            }
            ReadingPlaceEffect(
                restoreKey = restoreKey,
                posts = items,
                listState = listState,
                onRestore = {
                    restores++
                    restoreKey = null
                },
                onTopPost = { reported += it },
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun `brings the saved post to the top`() {
        show(saved = "15")
        compose.runOnIdle {
            assertEquals(16, listState.firstVisibleItemIndex)
            assertEquals(1, restores)
        }
    }

    @Test
    fun `gives up when the saved post is not there`() {
        show(saved = "gone")
        compose.runOnIdle {
            assertEquals(0, listState.firstVisibleItemIndex)
            assertEquals(1, restores)
        }
    }

    @Test
    fun `waits while nothing has loaded`() {
        show(saved = "15", posts = emptyList(), refresh = LoadState.Loading)
        compose.runOnIdle { assertEquals(0, restores) }
    }

    @Test
    fun `does nothing without a saved post`() {
        show(saved = null)
        compose.runOnIdle { assertEquals(0, restores) }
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
