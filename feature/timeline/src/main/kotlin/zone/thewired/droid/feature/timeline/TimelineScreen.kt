package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.ui.post.PostList
import kotlin.time.Instant

/** The space between the floating buttons and the screen's edge. */
private val FLOATING_MARGIN = 16.dp

/** The width of the line around the floating buttons. */
internal val FLOATING_BORDER = 1.dp

/** Room below the last post so it can scroll clear of the floating post button: a 48dp target and its margins. */
private val FLOATING_CLEARANCE = 48.dp + FLOATING_MARGIN * 2

/** Whether posts are shown although the last load from the server failed, so they are the saved ones. */
private val LazyPagingItems<Post>.isShowingSaved: Boolean
    get() = itemCount > 0 && loadState.mediator?.refresh is LoadState.Error

/**
 * A timeline: its posts under a header that switches between timelines, pulled down to refresh, with
 * a button that opens the composer floating over the list and failures shown through [snackbar].
 * While [state] counts new posts a button pinned at the top says how many wait and loads them. [now]
 * is a parameter so the caller decides when ages tick; [listState] lets it scroll the list. Where
 * [state] says a scrobble is available, a long press on the floating button offers one. Where the
 * saved posts are shown because the server could not be reached, a line above them says so.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimelineScreen(
    /** What the screen shows besides the posts. */
    state: TimelineUiState,
    posts: LazyPagingItems<Post>,
    now: Instant,
    actions: TimelineActions,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    Box(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background)) {
        PullToRefreshBox(
            isRefreshing = posts.loadState.refresh is LoadState.Loading && posts.itemCount > 0,
            onRefresh = actions.onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            PostList(
                posts = posts,
                now = now,
                onAction = actions.onAction,
                header = { TimelineTop(state = state, posts = posts, actions = actions) },
                listState = listState,
                contentPadding = PaddingValues(bottom = FLOATING_CLEARANCE),
                filterContext = state.kind.filterContext(),
                // The line about the saved posts says the refresh failed, and offers the retry.
                isRefreshBannerShown = !posts.isShowingSaved,
                emptyText = state.kind.emptyText(),
                isNew = { state.isNew(it.id) },
            )
        }
        if (state.newCount > 0) {
            NewPostsButton(
                count = state.newCount,
                onClick = actions.onShowNew,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
        PostButton(
            isScrobbleAvailable = state.isScrobbleAvailable,
            actions = actions,
            modifier = Modifier.align(Alignment.BottomEnd).padding(FLOATING_MARGIN),
        )
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomStart))
        if (state.isConsentAsked()) {
            ConnectedConsentDialog(onChoose = actions.onChooseConsent, onPostpone = actions.onPostponeConsent)
        }
    }
}

/** What sits above the posts: the timeline header and, while [posts] are the saved ones, a line saying so. */
@Composable
private fun TimelineTop(
    state: TimelineUiState,
    posts: LazyPagingItems<Post>,
    actions: TimelineActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        TimelineHeader(
            kind = state.kind,
            onSelectKind = actions.onSelectKind,
            lists = SwitcherLists(state.lists),
            onOpenLists = actions.onOpenLists,
            discovery = state.discovery,
        )
        if (state.kind == TimelineKind.Connected) {
            state.interests?.let { InterestPickerCard(picker = it, actions = actions) }
        }
        if (posts.isShowingSaved) {
            ErrorBanner(message = stringResource(R.string.timeline_showing_saved), onRetry = { posts.retry() })
        }
    }
}

/** The button that says how many [count] new posts wait and calls [onClick] to load them. */
@Composable
private fun NewPostsButton(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = pluralStringResource(R.plurals.timeline_new_posts, count, count)
    BracketButton(
        label = label,
        onClick = onClick,
        modifier =
            modifier
                .padding(FLOATING_MARGIN)
                .background(WiredTheme.colors.barBackground)
                .border(FLOATING_BORDER, WiredTheme.colors.borderFocus),
    )
}

/** What this timeline says when it has no posts, or null for the list's usual "nothing here yet". */
@Composable
@ReadOnlyComposable
private fun TimelineKind.emptyText(): String? =
    if (this == TimelineKind.Connected) stringResource(R.string.timeline_connected_empty) else null
