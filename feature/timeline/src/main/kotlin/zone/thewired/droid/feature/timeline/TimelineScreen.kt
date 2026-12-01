package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.ui.post.PostList
import kotlin.time.Instant

/** The space between the floating buttons and the screen's edge. */
private val FLOATING_MARGIN = 16.dp

/** The width of the line around the floating compose button. */
private val FLOATING_BORDER = 1.dp

/** Room below the last post so it can scroll clear of the floating post button: a 48dp target and its margins. */
private val FLOATING_CLEARANCE = 48.dp + FLOATING_MARGIN * 2

/**
 * A timeline: its posts under a header that switches between timelines, pulled down to refresh, with
 * a button that opens the composer floating over the list and failures shown through [snackbar].
 * While [newCount] is above zero a button pinned at the top says how many new posts wait and loads
 * them. [now] is a parameter so the caller decides when ages tick; [listState] lets it scroll the list.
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
    newCount: Int = 0,
    listState: LazyListState = rememberLazyListState(),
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
                listState = listState,
                contentPadding = PaddingValues(bottom = FLOATING_CLEARANCE),
            )
        }
        if (newCount > 0) {
            NewPostsButton(
                count = newCount,
                onClick = actions.onShowNew,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
        GlyphButton(
            glyph = Glyph.Compose,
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
