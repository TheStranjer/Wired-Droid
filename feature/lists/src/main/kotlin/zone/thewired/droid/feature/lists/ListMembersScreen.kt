package zone.thewired.droid.feature.lists

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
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
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.ui.account.AccountRow
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.core.ui.post.pagedListFooter

/** The space beside the rows and around the messages. */
private val SCREEN_PADDING = 12.dp

/** What sets the key of a search result apart from the key of the same account as a member. */
private const val SUGGESTION_KEY_PREFIX = "s"

/** What sets the key of a member apart from the key of the same account as a search result. */
private const val MEMBER_KEY_PREFIX = "m"

/** The key of the heading above the members. */
private const val HEADER_KEY = "wired:list-members:header"

/** The key of the row that says the list has nobody on it. */
private const val EMPTY_KEY = "wired:list-members:empty"

/**
 * The members of one list, titled [title]: a search among the accounts the reader follows, each result with an add
 * button, then the members, each with a remove button; tapping an account opens its profile.
 */
@Composable
public fun ListMembersScreen(
    title: String,
    state: ListMembersUiState,
    query: TextFieldState,
    members: LazyPagingItems<Author>,
    actions: ListMembersActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background).safeDrawingPadding()) {
        ScreenHeader(title = title, onBack = actions.onBack)
        state.error?.let { error ->
            ErrorBanner(message = error.label(), onRetry = null, onDismiss = actions.onDismissError)
        }
        SearchRow(query = query, isSearching = state.isSearching, onSearch = actions.onSearch)
        LazyColumn(modifier = Modifier.weight(1f)) {
            suggestionRows(state = state, actions = actions)
            item(key = HEADER_KEY) {
                PromptHeader(
                    title = stringResource(R.string.list_members_header),
                    modifier = Modifier.padding(horizontal = SCREEN_PADDING),
                )
            }
            memberRows(members = members, pendingIds = state.pendingIds, actions = actions)
            membersFooter(members)
        }
    }
}

/** The search field and its button, which waits while a search is running. */
@Composable
private fun SearchRow(
    query: TextFieldState,
    isSearching: Boolean,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = SCREEN_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            state = query,
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.list_members_search)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = { onSearch() },
        )
        BracketButton(
            label = stringResource(R.string.list_members_search_button),
            onClick = onSearch,
            enabled = !isSearching,
        )
    }
}

/** The search results, each with the button that adds it. */
private fun LazyListScope.suggestionRows(
    state: ListMembersUiState,
    actions: ListMembersActions,
) {
    items(state.suggestions, key = { SUGGESTION_KEY_PREFIX + it.id }) { account ->
        AccountButtonRow(account = account, onOpen = { actions.onOpenProfile(account.id) }) {
            BracketButton(
                label = stringResource(R.string.list_members_add),
                onClick = { actions.onAdd(account) },
                enabled = account.id !in state.pendingIds,
            )
        }
    }
}

/** The members, each with the button that removes it. */
private fun LazyListScope.memberRows(
    members: LazyPagingItems<Author>,
    pendingIds: Set<String>,
    actions: ListMembersActions,
) {
    items(count = members.itemCount, key = members.itemKey { MEMBER_KEY_PREFIX + it.id }) { index ->
        members[index]?.let { account ->
            AccountButtonRow(account = account, onOpen = { actions.onOpenProfile(account.id) }) {
                BracketButton(
                    label = stringResource(R.string.list_members_remove),
                    onClick = { actions.onRemove(account.id) },
                    enabled = account.id !in pendingIds,
                )
            }
        }
    }
}

/** What follows the members: how their paging is going, or that there are none. */
private fun LazyListScope.membersFooter(members: LazyPagingItems<Author>) {
    // The shared footer has an empty message of its own, so an empty list gets only this one.
    if (members.loadState.refresh is LoadState.NotLoading && members.itemCount == 0) {
        item(key = EMPTY_KEY) {
            Text(
                text = stringResource(R.string.list_members_empty),
                modifier = Modifier.padding(SCREEN_PADDING),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    } else {
        pagedListFooter(members)
    }
}

/** An [account], whose tap calls [onOpen], with [content] after it. */
@Composable
private fun AccountButtonRow(
    account: Author,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        AccountRow(account = account, onClick = onOpen, modifier = Modifier.weight(1f))
        content()
    }
}
