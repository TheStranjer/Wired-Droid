package zone.thewired.droid.feature.search

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.ui.account.AccountRow
import zone.thewired.droid.core.ui.post.ListFailure
import zone.thewired.droid.core.ui.post.PostCard
import kotlin.time.Instant

/** The space beside a section's heading. */
private val HEADING_PADDING = 12.dp

/** The space around the button that loads more. */
private val MORE_PADDING = 12.dp

/** The key of the row that says nothing was found. */
private const val NOTHING_KEY = "wired:search:nothing"

/** The key of the row that says the server could not find the handle searched for. */
private const val UNFOUND_KEY = "wired:search:unfound"

/** The key of the row that loads the next page. */
private const val MORE_KEY = "wired:search:more"

/**
 * Adds what the search results of [state] hold under [tab] to the list: the accounts, then the hashtags, then
 * the posts, each section under its heading and left out when empty or not picked, or one message when nothing
 * is left to show. Under the tabs that show accounts, a row first says when the handle searched for was not
 * found. Under a tab of one kind that may have more, a last row loads the next page.
 */
internal fun LazyListScope.searchResultItems(
    state: SearchUiState.Results,
    tab: SearchTab,
    now: Instant,
    actions: SearchActions,
) {
    val results = state.results
    val unfound = state.unfoundHandle?.takeIf { tab.shows(SearchTab.Accounts) }
    if (unfound != null) {
        item(
            key = UNFOUND_KEY,
        ) { NothingRow(text = stringResource(R.string.search_handle_unfound, unfound.toString())) }
    }
    if (results.isNothing(tab)) {
        if (unfound == null) item(key = NOTHING_KEY) { NothingRow(text = stringResource(R.string.search_nothing)) }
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
    moreRow(state = state, tab = tab, actions = actions)
}

/** Whether the section of [kind] shows under this tab. */
private fun SearchTab.shows(kind: SearchTab): Boolean = this == SearchTab.All || this == kind

/**
 * Adds the row for the next page of the kind [tab] shows alone, when that kind may have more: a progress bar
 * while it loads, why it failed with a retry button, or the button that asks for it.
 */
private fun LazyListScope.moreRow(
    state: SearchUiState.Results,
    tab: SearchTab,
    actions: SearchActions,
) {
    val type = tab.type() ?: return
    if (type !in state.moreTypes) return
    item(key = MORE_KEY) {
        when {
            state.loadingType == type -> {
                SearchProgress()
            }

            state.moreError != null -> {
                ListFailure(error = state.moreError, onRetry = { actions.onLoadMore(type) })
            }

            else -> {
                BracketButton(
                    label = stringResource(R.string.search_more),
                    onClick = { actions.onLoadMore(type) },
                    modifier = Modifier.padding(MORE_PADDING),
                )
            }
        }
    }
}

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
