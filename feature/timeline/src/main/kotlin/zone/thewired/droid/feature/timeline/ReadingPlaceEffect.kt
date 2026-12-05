package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import kotlinx.coroutines.flow.distinctUntilChanged
import zone.thewired.droid.core.model.Post

/** The list's first item is the timeline header; posts start after it. */
private const val HEADER_ITEMS = 1

/**
 * Brings the post [restoreKey] to the top of [listState] once it is among [posts], then calls [onRestore]; gives up
 * (and calls [onRestore]) when the posts have loaded without it. Reports the key of the post at the top of the
 * screen to [onTopPost] whenever it changes, or null while the header is at the top.
 */
@Composable
internal fun ReadingPlaceEffect(
    restoreKey: String?,
    posts: LazyPagingItems<Post>,
    listState: LazyListState,
    onRestore: () -> Unit,
    onTopPost: (String?) -> Unit,
) {
    val currentOnRestore by rememberUpdatedState(onRestore)
    val currentOnTopPost by rememberUpdatedState(onTopPost)
    // A key too: a refresh that adds nothing leaves the count as it was, and the search must still end.
    val isRefreshed = posts.loadState.refresh is LoadState.NotLoading
    LaunchedEffect(restoreKey, posts.itemCount, isRefreshed) {
        if (restoreKey != null) {
            val index = posts.itemSnapshotList.indexOfFirst { it?.timelineKey == restoreKey }
            val hasLoaded = isRefreshed && posts.itemCount > 0
            if (index >= 0) listState.scrollToItem(index + HEADER_ITEMS)
            if (index >= 0 || hasLoaded) currentOnRestore()
        }
    }
    LaunchedEffect(listState, posts) {
        snapshotFlow { posts.itemSnapshotList.getOrNull(listState.firstVisibleItemIndex - HEADER_ITEMS)?.timelineKey }
            .distinctUntilChanged()
            .collect { currentOnTopPost(it) }
    }
}
