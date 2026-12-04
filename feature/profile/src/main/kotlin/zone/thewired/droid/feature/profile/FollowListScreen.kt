package zone.thewired.droid.feature.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.ui.account.AccountRow
import zone.thewired.droid.core.ui.post.pagedListFooter

/** The space beside the heading and around the empty message. */
private val FOLLOW_LIST_PADDING = 12.dp

/** The key of the heading above the accounts. */
private const val HEADER_KEY = "wired:follows:header"

/** The key of the row that says the list has nobody on it. */
private const val EMPTY_KEY = "wired:follows:empty"

/** The [kind] list as [accounts], under its heading; tapping an account gives its id to [onOpenAccount]. */
@Composable
internal fun FollowListScreen(
    kind: FollowListKind,
    accounts: LazyPagingItems<Author>,
    onOpenAccount: (accountId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background)) {
        item(key = HEADER_KEY) {
            PromptHeader(
                title = stringResource(kind.titleRes()),
                modifier = Modifier.padding(horizontal = FOLLOW_LIST_PADDING),
            )
        }
        items(count = accounts.itemCount, key = accounts.itemKey { it.id }) { index ->
            accounts[index]?.let { AccountRow(account = it, onClick = { onOpenAccount(it.id) }) }
        }
        // The shared footer has an empty message of its own, so an empty list gets only this one.
        if (accounts.loadState.refresh is LoadState.NotLoading && accounts.itemCount == 0) {
            item(key = EMPTY_KEY) {
                Text(
                    text = stringResource(R.string.profile_follow_list_empty),
                    color = WiredTheme.colors.dim,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(FOLLOW_LIST_PADDING),
                )
            }
        } else {
            pagedListFooter(accounts)
        }
    }
}

/** The heading of this kind of list. */
@StringRes
private fun FollowListKind.titleRes(): Int =
    when (this) {
        FollowListKind.Followers -> R.string.profile_followers_title
        FollowListKind.Following -> R.string.profile_following_title
    }
