package zone.thewired.droid.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.ui.post.ListFailure
import kotlin.time.Instant

/** The space around the progress bar. */
private val PROGRESS_PADDING = 16.dp

/** The space around the hint shown while idle. */
private val HINT_PADDING = 12.dp

/** The key of the row with the query field. */
private const val FIELD_KEY = "wired:search:field"

/** The key of the row that shows what the search is doing or what went wrong. */
private const val STATUS_KEY = "wired:search:status"

/**
 * The search screen: a field for the query and, below it in the same scrolling list, what [state] says
 * to show: a hint of what to try while idle, a progress bar while searching, the found accounts, hashtags and posts,
 * or why the search failed with a retry button. [now] is a parameter so the caller decides when ages tick.
 */
@Composable
internal fun SearchScreen(
    query: TextFieldState,
    state: SearchUiState,
    now: Instant,
    actions: SearchActions,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.background(WiredTheme.colors.background)) {
        item(key = FIELD_KEY) { SearchField(query = query) }
        if (state is SearchUiState.Idle) {
            item(key = STATUS_KEY) {
                Text(
                    text = stringResource(R.string.search_idle_hint),
                    modifier = Modifier.padding(HINT_PADDING),
                    color = WiredTheme.colors.dim,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (state == SearchUiState.Searching) {
            item(key = STATUS_KEY) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().padding(PROGRESS_PADDING),
                    color = WiredTheme.colors.accent,
                    trackColor = WiredTheme.colors.borderIdle,
                )
            }
        }
        if (state is SearchUiState.Failed) {
            item(key = STATUS_KEY) { ListFailure(error = state.error, onRetry = actions.onRetry) }
        }
        if (state is SearchUiState.Results) {
            searchResultItems(results = state.results, now = now, actions = actions)
        }
    }
}
