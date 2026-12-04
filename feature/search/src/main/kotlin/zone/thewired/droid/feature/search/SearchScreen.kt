package zone.thewired.droid.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.ui.list.TabReselectEffect
import zone.thewired.droid.core.ui.post.ListFailure
import zone.thewired.droid.core.ui.post.label
import kotlin.time.Instant
import zone.thewired.droid.core.ui.R as UiR

/** The space around the progress bar. */
private val PROGRESS_PADDING = 16.dp

/** The space around the hint shown while idle. */
private val HINT_PADDING = 12.dp

/** The key and content type of the header item. */
private const val HEADER_KEY = "wired:search:header"

/** The key of the row with the query field. */
private const val FIELD_KEY = "wired:search:field"

/** The key of the row that shows what the search is doing or what went wrong. */
private const val STATUS_KEY = "wired:search:status"

/** The key of the banner that says the last refresh failed. */
private const val REFRESH_KEY = "wired:search:refresh"

/** The key of the row with the result tabs. */
private const val TABS_KEY = "wired:search:tabs"

/**
 * The search screen: a header, a field for the query and, below them in the same scrolling list, what
 * [state] says to show: a hint of what to try while idle, a progress bar while searching, the tabs and the
 * found results that [tab] picks, or why the search failed with a retry button. [now] is a parameter so the
 * caller decides when ages tick. Pulled down with results showing, it runs the query again; a failed refresh
 * shows a banner above the results. Tapping the search tab again scrolls back to the field and runs the query
 * again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchScreen(
    query: TextFieldState,
    state: SearchUiState,
    tab: SearchTab,
    now: Instant,
    actions: SearchActions,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    TabReselectEffect(listState = listState, onReselect = actions.onRefresh)
    PullToRefreshBox(
        isRefreshing = (state as? SearchUiState.Results)?.isRefreshing == true,
        onRefresh = actions.onRefresh,
        modifier = modifier,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(WiredTheme.colors.background),
            state = listState,
        ) {
            item(key = HEADER_KEY, contentType = HEADER_KEY) {
                ScreenHeader(title = stringResource(R.string.search_header))
            }
            item(key = FIELD_KEY) { SearchField(query = query, onSearch = actions.onSearch) }
            searchStateItems(state = state, tab = tab, now = now, actions = actions)
        }
    }
}

/** Adds the rows below the field that show what [state] says, with the results that [tab] picks. */
private fun LazyListScope.searchStateItems(
    state: SearchUiState,
    tab: SearchTab,
    now: Instant,
    actions: SearchActions,
) {
    when (state) {
        SearchUiState.Idle -> {
            item(key = STATUS_KEY) {
                Text(
                    text = stringResource(R.string.search_idle_hint),
                    modifier = Modifier.padding(HINT_PADDING),
                    color = WiredTheme.colors.dim,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        SearchUiState.Searching -> {
            item(key = STATUS_KEY) { SearchProgress() }
        }

        is SearchUiState.Failed -> {
            item(key = STATUS_KEY) { ListFailure(error = state.error, onRetry = actions.onRetry) }
        }

        is SearchUiState.Results -> {
            state.refreshError?.let { error ->
                item(key = REFRESH_KEY) {
                    ErrorBanner(
                        message = stringResource(UiR.string.list_refresh_failed, error.label()),
                        onRetry = actions.onRefresh,
                    )
                }
            }
            item(key = TABS_KEY) { SearchTabs(selected = tab, onSelect = actions.onSelectTab) }
            searchResultItems(state = state, tab = tab, now = now, actions = actions)
        }
    }
}

/** The bar that shows a request is on its way. */
@Composable
internal fun SearchProgress(modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        modifier = modifier.fillMaxWidth().padding(PROGRESS_PADDING),
        color = WiredTheme.colors.accent,
        trackColor = WiredTheme.colors.borderIdle,
    )
}
