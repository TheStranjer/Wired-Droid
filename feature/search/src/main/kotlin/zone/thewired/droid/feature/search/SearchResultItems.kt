package zone.thewired.droid.feature.search

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.ui.account.AccountRow
import zone.thewired.droid.core.ui.post.PostCard
import kotlin.time.Instant

/** The space beside a section's heading. */
private val HEADING_PADDING = 12.dp

/** The key of the row that says nothing was found. */
private const val NOTHING_KEY = "wired:search:nothing"

/**
 * Adds what the search [results] hold under [tab] to the list: the accounts, then the hashtags, then the
 * posts, each section under its heading and left out when empty or not picked, or one message when nothing
 * is left to show.
 */
internal fun LazyListScope.searchResultItems(
    results: SearchResults,
    tab: SearchTab,
    now: Instant,
    actions: SearchActions,
) {
    if (results.isNothing(tab)) {
        item(key = NOTHING_KEY) { NothingRow(text = stringResource(R.string.search_nothing)) }
        return
    }
    section(
        title = R.string.search_accounts,
        keyPrefix = "account",
        items = results.accounts.takeIf { tab.shows(SearchTab.Accounts) }.orEmpty(),
        key = { it.id },
    ) { account -> AccountRow(account = account, onClick = { actions.onOpenAccount(account.id) }) }
    section(
        title = R.string.search_hashtags,
        keyPrefix = "hashtag",
        items =
            results.hashtags
                .takeIf { tab.shows(SearchTab.Hashtags) }
                .orEmpty()
                .distinct(),
        key = { it },
    ) { name -> HashtagRow(name = name, onClick = { actions.onOpenHashtag(name) }) }
    section(
        title = R.string.search_posts,
        keyPrefix = "post",
        items = results.posts.takeIf { tab.shows(SearchTab.Posts) }.orEmpty(),
        key = { it.timelineKey },
    ) { post -> PostCard(post = post, now = now, onAction = { actions.onAction(post, it) }) }
}

/** Whether the section of [kind] shows under this tab. */
private fun SearchTab.shows(kind: SearchTab): Boolean = this == SearchTab.All || this == kind

/** Adds a heading titled [title] and a row for each of [items], unless there are none. */
private fun <T> LazyListScope.section(
    @StringRes title: Int,
    keyPrefix: String,
    items: List<T>,
    key: (T) -> String,
    row: @Composable (T) -> Unit,
) {
    if (items.isEmpty()) return
    item(key = "wired:search:$keyPrefix:heading") {
        PromptHeader(title = stringResource(title), modifier = Modifier.padding(horizontal = HEADING_PADDING))
    }
    items(items = items, key = { "wired:search:$keyPrefix:${key(it)}" }) { row(it) }
}
