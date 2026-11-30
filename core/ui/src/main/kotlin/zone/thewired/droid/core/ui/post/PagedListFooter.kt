package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.ui.R

/** The space around the rows below the posts. */
private val FOOTER_PADDING = 16.dp

/** The gap between the message and the button in a failed row. */
private val ROW_GAP = 8.dp

/** The key of the row below the posts. */
private const val FOOTER_KEY = "wired:list:footer"

/**
 * Adds the row below the paged [items] that tells what the list is doing, if there is anything to
 * tell: a progress bar, a retry button, an empty message or the error of a failed first load.
 */
public fun <T : Any> LazyListScope.pagedListFooter(items: LazyPagingItems<T>) {
    val refresh = items.loadState.refresh
    val append = items.loadState.append
    val isEmpty = items.itemCount == 0
    when {
        isEmpty && refresh is LoadState.Error -> {
            item(key = FOOTER_KEY) { FailedRow(error = refresh.error, onRetry = { items.retry() }) }
        }

        isEmpty && refresh is LoadState.NotLoading -> {
            item(key = FOOTER_KEY) { EmptyRow() }
        }

        append is LoadState.Loading -> {
            item(key = FOOTER_KEY) { LoadingRow() }
        }

        append is LoadState.Error -> {
            item(key = FOOTER_KEY) { RetryRow(onRetry = { items.retry() }) }
        }
    }
}

/** A progress bar for the next page. */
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

/** The message for a list with nothing in it. */
@Composable
private fun EmptyRow(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.list_empty),
        modifier = modifier.fillMaxWidth().padding(FOOTER_PADDING),
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.labelLarge,
        textAlign = TextAlign.Center,
    )
}

/** What went wrong with the first load, and a button to try again. */
@Composable
private fun FailedRow(
    error: Throwable,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(FOOTER_PADDING),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ROW_GAP),
    ) {
        Text(
            text = stringResource(R.string.list_error, error.toSessionError().label()),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
        )
        BracketButton(label = stringResource(R.string.list_retry), onClick = onRetry)
    }
}
