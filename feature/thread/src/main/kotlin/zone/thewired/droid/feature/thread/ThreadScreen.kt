package zone.thewired.droid.feature.thread

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.post.PostCard
import zone.thewired.droid.core.ui.post.label
import kotlin.time.Instant
import zone.thewired.droid.core.ui.R as UiR

/** The space below the focus details, and around the progress bar and the failure message. */
private val SCREEN_PADDING = 12.dp

/** How far a reply to another reply is pushed in. */
private val INDENT = 12.dp

/** The width of the line along the left edge of the post the thread was opened at. */
private val FOCUS_BORDER = 2.dp

/** The gap between the failure message and its button. */
private val FAILURE_GAP = 8.dp

/**
 * A thread: a heading with a back button, then the posts the focus answers, the focus itself marked
 * with a line along its left edge and followed by its details, and the replies. While [state] is
 * loading it shows a progress bar, and when it failed the reason with a retry button. [now] is a
 * parameter so the caller decides when ages tick. What the reader asks for goes through [actions].
 * Pulled down, it fetches the thread again; a failed refresh shows a banner above the posts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ThreadScreen(
    state: ThreadUiState,
    now: Instant,
    actions: ThreadActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background)) {
        ScreenHeader(title = stringResource(R.string.thread_header), onBack = actions.onBack)
        if (state is ThreadUiState.Loaded) {
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = actions.onRefresh,
                modifier = Modifier.weight(1f),
            ) {
                Column {
                    state.refreshError?.let { error ->
                        ErrorBanner(
                            message = stringResource(UiR.string.list_refresh_failed, error.label()),
                            onRetry = actions.onRefresh,
                        )
                    }
                    ThreadPosts(
                        thread = state.thread,
                        now = now,
                        onAction = actions.onAction,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else if (state is ThreadUiState.Failed) {
            FailedThread(error = state.error, onRetry = actions.onRetry)
        } else {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().padding(SCREEN_PADDING),
                color = WiredTheme.colors.accent,
                trackColor = WiredTheme.colors.borderIdle,
            )
        }
    }
}

/** What went wrong with fetching the thread, and a button to try again. */
@Composable
private fun FailedThread(
    error: SessionError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(SCREEN_PADDING),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(FAILURE_GAP),
    ) {
        Text(
            text = stringResource(UiR.string.list_error, error.label()),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
        )
        BracketButton(label = stringResource(UiR.string.list_retry), onClick = onRetry)
    }
}

/**
 * The posts of [thread] in reading order. The list starts out scrolled to the focus, so the posts
 * it answers wait above it. Replies that do not answer the focus directly are indented one step.
 * The reader's thread filters apply to every post but the focus, which was opened on purpose.
 */
@Composable
private fun ThreadPosts(
    thread: PostThread,
    now: Instant,
    onAction: (Post, PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) { listState.scrollToItem(thread.ancestors.size) }
    LazyColumn(modifier = modifier, state = listState) {
        items(items = thread.ancestors, key = { it.timelineKey }) { post ->
            PostCard(
                post = post,
                now = now,
                onAction = { action -> onAction(post, action) },
                filterContext = FilterContext.Thread,
            )
        }
        item(key = thread.focus.timelineKey) {
            FocusFrame {
                Column {
                    PostCard(post = thread.focus, now = now, onAction = { action -> onAction(thread.focus, action) })
                    FocusDetails(
                        post = thread.focus,
                        onAction = { action -> onAction(thread.focus, action) },
                        modifier = Modifier.padding(bottom = SCREEN_PADDING),
                    )
                }
            }
        }
        items(items = thread.descendants, key = { it.timelineKey }) { post ->
            val indent = if (post.replyToId == thread.focus.id) 0.dp else INDENT
            PostCard(
                post = post,
                now = now,
                onAction = { action -> onAction(post, action) },
                modifier = Modifier.padding(start = indent),
                filterContext = FilterContext.Thread,
            )
        }
    }
}

/** Draws a line along the left edge of [content], in the colour of a focused border. */
@Composable
private fun FocusFrame(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier.background(WiredTheme.colors.borderFocus)) {
        Box(modifier = Modifier.padding(start = FOCUS_BORDER).background(WiredTheme.colors.background)) {
            content()
        }
    }
}
