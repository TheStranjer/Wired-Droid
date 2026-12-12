package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.ui.R

/** The space around the rows below the posts. */
private val FOOTER_PADDING = 16.dp

/** The key of the row below the posts. */
private const val FOOTER_KEY = "wired:list:footer"

/** The key of the banner that says the last refresh failed. */
private const val REFRESH_BANNER_KEY = "wired:list:refresh-failed"

/**
 * Adds, when the paged [items] are showing but their last refresh failed, a banner that says why and
 * offers to try again. Call it before the items so it sits where the reader pulled. Without items, or
 * when the refresh did not fail, it adds nothing: [pagedListFooter] covers an empty list.
 */
public fun <T : Any> LazyListScope.pagedListRefreshBanner(items: LazyPagingItems<T>) {
    val refresh = items.loadState.refresh
    if (items.itemCount > 0 && refresh is LoadState.Error) {
        item(key = REFRESH_BANNER_KEY, contentType = REFRESH_BANNER_KEY) {
            ErrorBanner(
                message = stringResource(R.string.list_refresh_failed, refresh.error.toSessionError().label()),
                onRetry = { items.retry() },
            )
        }
    }
}

/**
 * Brings the banner of [pagedListRefreshBanner] into view when the refresh of [items] fails while the
 * reader is at the start of the list. A lazy list otherwise holds on to the item it was showing, which
 * leaves a banner added before it out of sight. A reader who has scrolled away is not moved. Call it
 * next to the list that [listState] belongs to.
 */
@Composable
public fun <T : Any> RefreshBannerReveal(
    items: LazyPagingItems<T>,
    listState: LazyListState,
) {
    val isFailed = items.loadState.refresh is LoadState.Error
    // A side effect runs before the list is measured again, so it still tells where the reader was.
    SideEffect {
        if (isFailed && !listState.canScrollBackward) {
            listState.requestScrollToItem(index = 0)
        }
    }
}

/**
 * Adds the row below the paged [items] that tells what the list is doing, if there is anything to
 * tell: a progress bar for the first or the next page, a retry button, an empty message ([emptyText],
 * or "nothing here yet" when null) or the error of a failed first load.
 */
public fun <T : Any> LazyListScope.pagedListFooter(
    items: LazyPagingItems<T>,
    emptyText: String? = null,
) {
    val refresh = items.loadState.refresh
    val append = items.loadState.append
    val isEmpty = items.itemCount == 0
    when {
        isEmpty && refresh is LoadState.Error -> {
            item(key = FOOTER_KEY) {
                ListFailure(error = refresh.error.toSessionError(), onRetry = { items.retry() })
            }
        }

        isEmpty && refresh is LoadState.Loading -> {
            item(key = FOOTER_KEY) { LoadingRow() }
        }

        isEmpty && refresh is LoadState.NotLoading -> {
            item(key = FOOTER_KEY) { EmptyRow(text = emptyText) }
        }

        append is LoadState.Loading -> {
            item(key = FOOTER_KEY) { LoadingRow() }
        }

        append is LoadState.Error -> {
            item(key = FOOTER_KEY) { RetryRow(onRetry = { items.retry() }) }
        }
    }
}

/** A progress bar for a page on its way. */
@Composable
private fun LoadingRow(modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        modifier = modifier.fillMaxWidth().padding(FOOTER_PADDING),
        color = WiredTheme.colors.accent,
        trackColor = WiredTheme.colors.borderIdle,
    )
}

/** A retry button for a page that failed to load. */
@Composable
private fun RetryRow(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BracketButton(label = stringResource(R.string.list_retry), onClick = onRetry)
    }
}

/** The row that says the list is empty: [text], or "nothing here yet" when null. */
@Composable
private fun EmptyRow(
    text: String?,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text ?: stringResource(R.string.list_empty),
        modifier = modifier.fillMaxWidth().padding(FOOTER_PADDING),
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.labelLarge,
        textAlign = TextAlign.Center,
    )
}
