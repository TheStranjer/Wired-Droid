package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.ui.post.PostList
import kotlin.time.Instant

/** The space between the floating buttons and the screen's edge. */
private val FLOATING_MARGIN = 16.dp

/** The width of the line around the floating compose button. */
private val FLOATING_BORDER = 1.dp

/**
 * A timeline: its posts under a header that switches between timelines, pulled down to refresh, with
 * a button that opens the composer floating over the list and failures shown through [snackbar].
 * [now] is a parameter so the caller decides when ages tick.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimelineScreen(
    kind: TimelineKind,
    posts: LazyPagingItems<Post>,
    now: Instant,
    actions: TimelineActions,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background)) {
        PullToRefreshBox(
            isRefreshing = posts.loadState.refresh is LoadState.Loading,
            onRefresh = actions.onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            PostList(
                posts = posts,
                now = now,
                onAction = actions.onAction,
                header = { TimelineHeader(kind = kind, onSelectKind = actions.onSelectKind) },
            )
        }
        BracketButton(
            label = stringResource(R.string.timeline_compose),
            onClick = actions.onCompose,
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(FLOATING_MARGIN)
                    .background(WiredTheme.colors.barBackground)
                    .border(FLOATING_BORDER, WiredTheme.colors.borderFocus),
        )
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomStart))
    }
}
