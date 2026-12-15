package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.list.TabReselectEffect
import kotlin.time.Instant

/** The key of the header row, which no post's key can equal. */
private const val HEADER_KEY = "wired:list:header"

/** The key of the row after the posts and what the list says about its state. */
private const val CLOSING_KEY = "wired:list:closing"

/**
 * A scrolling list of [posts], each one a [PostCard] keyed by its timeline key. [header] is shown
 * above the first post and [footer] below the last row. At the end of the list it shows what is
 * going on: a progress bar while the next page loads, a retry button when that failed, and for an
 * empty list either a message that nothing is there or the error with a retry button. [onAction]
 * gets the post an action was taken on. [now] is a parameter so the caller decides when ages tick;
 * [listState] lets the caller scroll the list. [contentPadding] is the space around the posts, e.g.
 * room for a floating button. Above the posts, a banner says when the last refresh failed, with a
 * retry button. Tapping its bottom-bar tab again scrolls it to the top and refreshes it.
 * [filterContext] is passed to every card. A caller that reports a failed refresh itself turns
 * [isRefreshBannerShown] off, so the reader is not told twice. [emptyText] is what an empty list says
 * instead of "nothing here yet". The cards of the posts [isNew] picks are labelled as new.
 */
@Composable
public fun PostList(
    posts: LazyPagingItems<Post>,
    now: Instant,
    onAction: (Post, PostAction) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    areAvatarsShown: Boolean = true,
    isMediaShown: Boolean = true,
    filterContext: FilterContext? = null,
    footer: (@Composable () -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(),
    isRefreshBannerShown: Boolean = true,
    emptyText: String? = null,
    isNew: (Post) -> Boolean = { false },
) {
    RefreshBannerReveal(items = posts, listState = listState)
    TabReselectEffect(listState = listState, onReselect = posts::refresh)
    LazyColumn(modifier = modifier.fillMaxSize(), state = listState, contentPadding = contentPadding) {
        if (header != null) {
            item(key = HEADER_KEY, contentType = HEADER_KEY) { header() }
        }
        if (isRefreshBannerShown) pagedListRefreshBanner(posts)
        items(count = posts.itemCount, key = posts.itemKey { it.timelineKey }) { index ->
            posts[index]?.let { post ->
                PostCard(
                    post = post,
                    now = now,
                    onAction = { action -> onAction(post, action) },
                    areAvatarsShown = areAvatarsShown,
                    isMediaShown = isMediaShown,
                    filterContext = filterContext,
                    isNew = isNew(post),
                )
            }
        }
        pagedListFooter(items = posts, emptyText = emptyText)
        if (footer != null) {
            item(key = CLOSING_KEY, contentType = CLOSING_KEY) { footer() }
        }
    }
}
