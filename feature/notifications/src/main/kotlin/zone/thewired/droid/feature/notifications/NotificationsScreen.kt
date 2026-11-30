package zone.thewired.droid.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.post.PostAction
import kotlin.time.Instant

/**
 * The notifications, newest first, pulled down to refresh. Each row says what happened; what a tap
 * does depends on the row: [onAction] gets the post an action was taken on, [onOpenAccount] the
 * account of a follow. At the end of the list it shows what is going on: a progress bar while the next
 * page loads, a retry button when that failed, and for an empty list a message or the error.
 * [now] is a parameter so the caller decides when ages tick.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationsScreen(
    items: LazyPagingItems<Notification>,
    now: Instant,
    onAction: (Post, PostAction) -> Unit,
    onOpenAccount: (Author) -> Unit,
    modifier: Modifier = Modifier,
) {
    PullToRefreshBox(
        isRefreshing = items.loadState.refresh is LoadState.Loading,
        onRefresh = { items.refresh() },
        modifier = modifier.fillMaxSize().background(WiredTheme.colors.background),
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(count = items.itemCount, key = items.itemKey { it.id }) { index ->
                items[index]?.let { notification ->
                    NotificationRow(
                        notification = notification,
                        now = now,
                        onAction = onAction,
                        onOpenAccount = onOpenAccount,
                    )
                }
            }
            notificationsFooter(items)
        }
    }
}
