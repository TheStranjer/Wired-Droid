package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.feature.timeline.impressions.VisibleItem
import zone.thewired.droid.feature.timeline.impressions.isSeenKept

/**
 * Tells this view model which of [posts] the list of [listState] has laid out and where, and whether the app is in
 * front, so it can measure how long each post is looked at.
 */
@Composable
internal fun TimelineViewModel.ImpressionEffect(
    posts: LazyPagingItems<Post>,
    listState: LazyListState,
) {
    val shown by state.collectAsStateWithLifecycle()
    // A key below: the posts already on screen must be reported again once the reader turns out to be measured.
    val isSeenKept = shown.isSeenKept()
    LaunchedEffect(listState, posts, isSeenKept) {
        snapshotFlow { listState.layoutInfo to (posts.loadState.refresh is LoadState.NotLoading) }
            .collect { (layout, isSettled) ->
                // Until a new timeline has loaded the list still holds the posts of the one before it.
                val items = if (isSettled) layout.toVisibleItems(posts) else emptyList()
                onListLayout(
                    items = items,
                    viewportStart = layout.viewportStartOffset,
                    viewportEnd = layout.viewportEndOffset,
                )
            }
    }
    // A screen that covers the timeline takes the list away without stopping the app.
    DisposableEffect(this) {
        onDispose { onListLayout(items = emptyList(), viewportStart = 0, viewportEnd = 0) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { onAppForeground(isInFront = false) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { onAppForeground(isInFront = true) }
}

/** The laid-out posts among [posts]; the header and footer rows have other keys and drop out. */
private fun LazyListLayoutInfo.toVisibleItems(posts: LazyPagingItems<Post>): List<VisibleItem> {
    val loaded = posts.itemSnapshotList.items.associateBy { it.timelineKey }
    return visibleItemsInfo.mapNotNull { item ->
        loaded[item.key]?.let { VisibleItem(postId = it.id, top = item.offset, size = item.size) }
    }
}
