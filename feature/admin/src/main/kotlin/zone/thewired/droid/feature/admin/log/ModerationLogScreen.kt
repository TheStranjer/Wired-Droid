package zone.thewired.droid.feature.admin.log

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminLogEntry
import zone.thewired.droid.core.ui.post.pagedListFooter
import zone.thewired.droid.core.ui.time.rememberNow
import zone.thewired.droid.feature.admin.R

/** The space beside the search field and around the empty message. */
private val SCREEN_PADDING = 12.dp

/** The key of the row that says there is nothing to show. */
private const val EMPTY_KEY = "wired:admin-log:empty"

/** The moderation log: a search field, then the entries matching [search], newest first, with an empty state. */
@Composable
public fun ModerationLogScreen(
    account: String?,
    search: String?,
    searchField: TextFieldState,
    entries: LazyPagingItems<AdminLogEntry>,
    actions: ModerationLogActions,
    modifier: Modifier = Modifier,
) {
    val now = rememberNow()
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background).safeDrawingPadding()) {
        ScreenHeader(
            title = stringResource(R.string.admin_section_moderation_log),
            onBack = actions.onBack,
            account = account,
        )
        LogSearchRow(searchField = searchField, onSearch = actions.onSearch)
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(count = entries.itemCount, key = entries.itemKey { it.id }) { index ->
                entries[index]?.let { entry -> LogEntryRow(entry = entry, now = now) }
            }
            logFooter(entries = entries, search = search)
        }
    }
}

/** The search field and its button. */
@Composable
private fun LogSearchRow(
    searchField: TextFieldState,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = SCREEN_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            state = searchField,
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.admin_log_search)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = { onSearch() },
        )
        BracketButton(label = stringResource(R.string.admin_users_search_button), onClick = onSearch)
    }
}

/** What follows the entries: how their paging is going, or that the log or the [search] has none. */
private fun LazyListScope.logFooter(
    entries: LazyPagingItems<AdminLogEntry>,
    search: String?,
) {
    // The shared footer has an empty message of its own, so an empty list gets only this one.
    if (entries.loadState.refresh is LoadState.NotLoading && entries.itemCount == 0) {
        item(key = EMPTY_KEY) {
            Text(
                text = stringResource(if (search == null) R.string.admin_log_empty else R.string.admin_log_no_match),
                modifier = Modifier.padding(SCREEN_PADDING),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    } else {
        pagedListFooter(entries)
    }
}
