package zone.thewired.droid.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.list.TabReselectEffect
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.post.RefreshBannerReveal
import zone.thewired.droid.core.ui.post.pagedListFooter
import zone.thewired.droid.core.ui.post.pagedListRefreshBanner
import kotlin.time.Instant

/** The key and content type of the header item. */
private const val HEADER_KEY = "wired:notifications:header"

/**
 * The notifications, newest first, under a header that scrolls with them, pulled down to refresh. Each
 * row says what happened; what a tap does depends on the row: [onAction] gets the post an action was
 * taken on, [onOpenAccount] the account of a follow. At the end of the list it shows what is going on:
 * a progress bar while the first or the next page loads, a retry button when that failed, and for an
 * empty list a message or the error. While [newCount] is above zero a button pinned at the top says how
 * many new notifications wait and calls [onShowNew]. [now] is a parameter so the caller decides when
 * ages tick; [listState] lets it scroll the list. Above the notifications, a banner says when the last
 * refresh failed, with a retry button. Tapping the notifications tab again scrolls to the newest and
 * refreshes. Above the list, when there is a choice, a line of [filters] with [filter] lit;
 * [onSelectFilter] gets the one tapped. [followAnswers] holds the follow requests answered so far, by the id
 * of the account that asked; [onAnswerFollowRequest] gets the answer the reader taps.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationsScreen(
    items: LazyPagingItems<NotificationEntry>,
    now: Instant,
    onAction: (Post, PostAction) -> Unit,
    onOpenAccount: (Author) -> Unit,
    modifier: Modifier = Modifier,
    newCount: Int = 0,
    onShowNew: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    filters: FilterChoices = FilterChoices(listOf(NotificationFilter.All)),
    filter: NotificationFilter = NotificationFilter.All,
    onSelectFilter: (NotificationFilter) -> Unit = {},
    followAnswers: FollowAnswers = FollowAnswers(),
    onAnswerFollowRequest: (Author, FollowAnswer) -> Unit = { _, _ -> },
) {
    RefreshBannerReveal(items = items, listState = listState)
    TabReselectEffect(listState = listState, onReselect = items::refresh)
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background)) {
        if (filters.items.size > 1) {
            NotificationFilterChips(filters = filters, selected = filter, onSelect = onSelectFilter)
        }
        PullToRefreshBox(
            isRefreshing = items.loadState.refresh is LoadState.Loading && items.itemCount > 0,
            onRefresh = { items.refresh() },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            NotificationList(items = items, listState = listState) { entry ->
                NotificationRow(
                    notification = entry.notification,
                    now = now,
                    onAction = onAction,
                    onOpenAccount = onOpenAccount,
                    count = entry.count,
                    followAnswer = followAnswers.byAccount[entry.notification.account.id],
                    onAnswerFollowRequest = onAnswerFollowRequest,
                )
            }
            if (newCount > 0) {
                NewNotificationsButton(
                    count = newCount,
                    onClick = onShowNew,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }
    }
}

/** The header and a [row] for each of [items], with what is going on shown above and below them. */
@Composable
private fun NotificationList(
    items: LazyPagingItems<NotificationEntry>,
    listState: LazyListState,
    modifier: Modifier = Modifier,
    row: @Composable (NotificationEntry) -> Unit,
) {
    LazyColumn(modifier = modifier.fillMaxSize(), state = listState) {
        item(key = HEADER_KEY, contentType = HEADER_KEY) {
            ScreenHeader(title = stringResource(R.string.notifications_header))
        }
        pagedListRefreshBanner(items)
        items(count = items.itemCount, key = items.itemKey { it.key }) { index ->
            items[index]?.let { entry -> row(entry) }
        }
        pagedListFooter(items)
    }
}

/** The space between the button for new notifications and the screen's edge. */
private val NEW_MARGIN = 16.dp

/** The width of the line around the button for new notifications. */
private val NEW_BORDER = 1.dp

/** The button that says how many [count] new notifications wait and calls [onClick] to load them. */
@Composable
private fun NewNotificationsButton(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = pluralStringResource(R.plurals.notifications_new, count, count)
    BracketButton(
        label = label,
        onClick = onClick,
        modifier =
            modifier
                .padding(NEW_MARGIN)
                .background(WiredTheme.colors.barBackground)
                .border(NEW_BORDER, WiredTheme.colors.borderFocus),
    )
}
