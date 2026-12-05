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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import zone.thewired.droid.core.model.Post

/** The list's first item is the timeline header; posts start after it. */
private const val HEADER_ITEMS = 1

/**
 * Brings the post [restoreKey] to the top of [listState], loading more of [posts] until it is among them, then
 * calls [onRestore]. It gives up when the older pages it may load, or the whole list, have gone by without the
 * post, and then calls [onRestore] saying it is too far back; a failed load ends the search too, without saying
 * so. Reports the key of the post at the top of the screen to [onTopPost] whenever it changes, or null while the
 * header is at the top.
 */
@Composable
internal fun ReadingPlaceEffect(
    restoreKey: String?,
    posts: LazyPagingItems<Post>,
    listState: LazyListState,
    onRestore: (isTooFarBack: Boolean) -> Unit,
    onTopPost: (String?) -> Unit,
) {
    val currentOnRestore by rememberUpdatedState(onRestore)
    val currentOnTopPost by rememberUpdatedState(onTopPost)
    LaunchedEffect(restoreKey, posts) {
        if (restoreKey != null) {
            val end = posts.search(restoreKey)
            if (end is SearchStep.Found) listState.scrollToItem(end.index + HEADER_ITEMS)
            currentOnRestore(end is SearchStep.GiveUp && end.isTooFarBack)
        }
    }
    LaunchedEffect(listState, posts) {
        snapshotFlow { posts.itemSnapshotList.getOrNull(listState.firstVisibleItemIndex - HEADER_ITEMS)?.timelineKey }
            .distinctUntilChanged()
            .collect { currentOnTopPost(it) }
    }
}

/** Looks for the post [key], loading what the search asks for, and returns how it ended. */
private suspend fun LazyPagingItems<Post>.search(key: String): SearchStep {
    val placeSearch = PlaceSearch(key)
    return snapshotFlow { loaded() }
        .map { placeSearch.next(it) }
        .onEach { carryOut(it) }
        .first { it is SearchStep.Found || it is SearchStep.GiveUp }
}

/** What the list holds and is doing now. */
private fun LazyPagingItems<Post>.loaded(): LoadedPosts {
    val states = loadState
    val mediator = states.mediator
    return LoadedPosts(
        keys = itemSnapshotList.items.map { it.timelineKey },
        isRefreshing = states.refresh is LoadState.Loading,
        hasFailed = listOf(states.refresh, states.prepend, states.append).any { it is LoadState.Error },
        isNewestLoaded = states.source.prepend.endOfPaginationReached,
        isOldestLoaded =
            states.source.append.endOfPaginationReached &&
                (mediator == null || mediator.append.endOfPaginationReached),
        isSavedCopy = mediator != null,
    )
}

/** Asks the list for what [step] needs; reading an item at an end is what makes it load past that end. */
private fun LazyPagingItems<Post>.carryOut(step: SearchStep) {
    if (step == SearchStep.Refresh) refresh()
    if (step == SearchStep.LoadNewer) {
        val _ = get(index = 0)
    }
    if (step == SearchStep.LoadOlder) {
        val _ = get(itemCount - 1)
    }
}
