package zone.thewired.droid.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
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

/** The list key of the button that opens the follow requests; no notification key looks like it. */
private const val FOLLOW_REQUESTS_KEY = "follow_requests"

/** The space between the button that opens the follow requests and the screen's sides. */
private val OPEN_PADDING = 12.dp

/**
 * The notifications, newest first, under a header that scrolls with them, pulled down to refresh. Each
 * row says what happened; what a tap does depends on the row: [onAction] gets the post an action was
 * taken on, [onOpenAccount] the account of a follow. At the end of the list it shows what is going on:
 * a progress bar while the first or the next page loads, a retry button when that failed, and for an
 * empty list a message or the error. [state] is what the screen shows besides the notifications. While its
 * count of new ones is above zero a button pinned at the top says how many new notifications wait and calls
 * [onShowNew]. [now] is a parameter so the caller decides when ages tick; [listState] lets it scroll the
 * list. Above the notifications, a banner says when the last refresh failed, with a retry button. Tapping the
 * notifications tab again scrolls to the newest and refreshes. Above the list, when there is a choice, a line
 * of the state's filters with the chosen one lit, and the header names it as a path, like
 * notifications/mentions; [onSelectFilter] gets the one tapped. A follow request
 * answered in the state says so; [onAnswerFollowRequest] gets the answer the reader taps. While the chosen
 * filter is the follows, the list starts, under its header, with a button that calls [onOpenFollowRequests].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationsScreen(
    items: LazyPagingItems<NotificationEntry>,
    now: Instant,
    onAction: (Post, PostAction) -> Unit,
    onOpenAccount: (Author) -> Unit,
    modifier: Modifier = Modifier,
    state: NotificationsUiState = NotificationsUiState(),
    onShowNew: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    onSelectFilter: (NotificationFilter) -> Unit = {},
    onAnswerFollowRequest: (Author, FollowAnswer) -> Unit = { _, _ -> },
    onOpenFollowRequests: () -> Unit = {},
) {
    RefreshBannerReveal(items = items, listState = listState)
    TabReselectEffect(listState = listState, onReselect = items::refresh)
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background)) {
        if (state.filters.size > 1) {
            NotificationFilterRow(
                filters = FilterChoices(state.filters),
                selected = state.filter,
                onSelect = onSelectFilter,
            )
        }
        PullToRefreshBox(
            isRefreshing = items.loadState.refresh is LoadState.Loading && items.itemCount > 0,
            onRefresh = { items.refresh() },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            NotificationList(
                items = items,
                listState = listState,
                filter = state.filter,
                onOpenFollowRequests = onOpenFollowRequests.takeIf { state.filter == NotificationFilter.Follows },
            ) { entry ->
                NotificationRow(
                    notification = entry.notification,
                    now = now,
                    onAction = onAction,
                    onOpenAccount = onOpenAccount,
                    count = entry.count,
                    followAnswer = state.followAnswers[entry.notification.account.id],
                    onAnswerFollowRequest = onAnswerFollowRequest,
                )
            }
            if (state.newCount > 0) {
                NewNotificationsButton(
                    count = state.newCount,
                    onClick = onShowNew,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }
    }
}

/**
 * The header, named for the chosen [filter], and a [row] for each of [items], with what is going on shown
 * above and below them. Under the header, when [onOpenFollowRequests] is given, a button that calls it.
 */
@Composable
private fun NotificationList(
    items: LazyPagingItems<NotificationEntry>,
    listState: LazyListState,
    filter: NotificationFilter,
    modifier: Modifier = Modifier,
    onOpenFollowRequests: (() -> Unit)? = null,
    row: @Composable (NotificationEntry) -> Unit,
) {
    LazyColumn(modifier = modifier.fillMaxSize(), state = listState) {
        item(key = HEADER_KEY, contentType = HEADER_KEY) {
            ScreenHeader(title = stringResource(filter.headerRes()))
        }
        onOpenFollowRequests?.let { followRequestsItem(it) }
        pagedListRefreshBanner(items)
        items(count = items.itemCount, key = items.itemKey { it.key }) { index ->
            items[index]?.let { entry -> row(entry) }
        }
        pagedListFooter(items)
    }
}

/** The list item with the button that calls [onOpen] to show the waiting follow requests. */
private fun LazyListScope.followRequestsItem(onOpen: () -> Unit) {
    item(key = FOLLOW_REQUESTS_KEY) {
        BracketButton(
            label = stringResource(R.string.follow_requests_open),
            onClick = onOpen,
            modifier = Modifier.padding(horizontal = OPEN_PADDING),
        )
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
