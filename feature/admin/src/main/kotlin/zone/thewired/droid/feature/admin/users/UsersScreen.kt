package zone.thewired.droid.feature.admin.users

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
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.protocol.admin.AdminUserQuery
import zone.thewired.droid.core.ui.post.pagedListFooter
import zone.thewired.droid.feature.admin.R

/** The space beside the search field and around the empty message. */
private val SCREEN_PADDING = 12.dp

/** The key of the row that says no account matches. */
private const val EMPTY_KEY = "wired:admin-users:empty"

/**
 * The users list: a header with a back button and [account], the search, three filter rows with the choices of
 * [query] lit, then [users] (each row opens its account through the `onOpen` of [actions]), an empty state, or the
 * paging footer.
 */
@Composable
public fun UsersScreen(
    account: String?,
    query: AdminUserQuery,
    searchText: TextFieldState,
    users: LazyPagingItems<AdminUser>,
    actions: UsersActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background).safeDrawingPadding()) {
        ScreenHeader(
            title = stringResource(R.string.admin_section_users),
            onBack = actions.onBack,
            account = account,
        )
        SearchRow(searchText = searchText, onSearch = actions.onSearch)
        UserFilters(query = query, actions = actions)
        LazyColumn(modifier = Modifier.weight(1f)) {
            userRows(users = users, onOpen = actions.onOpen)
            usersFooter(users)
        }
    }
}

/** The search field and its button. */
@Composable
private fun SearchRow(
    searchText: TextFieldState,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = SCREEN_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            state = searchText,
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.admin_users_search)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = { onSearch() },
        )
        BracketButton(label = stringResource(R.string.admin_users_search_button), onClick = onSearch)
    }
}

/** The accounts, each opening through [onOpen]. */
private fun LazyListScope.userRows(
    users: LazyPagingItems<AdminUser>,
    onOpen: (String) -> Unit,
) {
    items(count = users.itemCount, key = users.itemKey { it.id }) { index ->
        users[index]?.let { user ->
            UserRow(user = user, onOpen = { onOpen(user.id) })
        }
    }
}

/** What follows the accounts: how their paging is going, or that none match. */
private fun LazyListScope.usersFooter(users: LazyPagingItems<AdminUser>) {
    // The shared footer has an empty message of its own, so an empty list gets only this one.
    if (users.loadState.refresh is LoadState.NotLoading && users.itemCount == 0) {
        item(key = EMPTY_KEY) {
            Text(
                text = stringResource(R.string.admin_users_empty),
                modifier = Modifier.padding(SCREEN_PADDING),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    } else {
        pagedListFooter(users)
    }
}
