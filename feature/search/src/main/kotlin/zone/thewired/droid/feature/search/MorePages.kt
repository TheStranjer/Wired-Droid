package zone.thewired.droid.feature.search

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SEARCH_PAGE_SIZE
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.protocol.session.SearchType
import zone.thewired.droid.core.protocol.session.SessionError

/** The pages loaded after the first answer to [query], kept apart so a new query drops them at once. */
internal data class MorePages(
    /** The query the pages belong to. */
    val query: String = "",
    /** The accounts of the later pages. */
    val accounts: List<Author> = emptyList(),
    /** The posts of the later pages. */
    val posts: List<Post> = emptyList(),
    /** The hashtags of the later pages. */
    val hashtags: List<String> = emptyList(),
    /** The kinds whose last page came back short, so they have no more. */
    val exhausted: Set<SearchType> = emptySet(),
    /** The kind being loaded, or null. */
    val loading: SearchType? = null,
    /** Why the last page failed, or null. */
    val error: SessionError? = null,
)

/** These pages after the request for the next page of [type] ended with [outcome]. */
internal fun MorePages.appended(
    type: SearchType,
    outcome: Outcome<SearchResults>,
): MorePages =
    when (outcome) {
        is Outcome.Success -> withPage(type = type, page = outcome.value)
        is Outcome.Failure -> copy(loading = null, error = outcome.error)
    }

/**
 * These results with the later pages of [more] after them, and which kinds may have more: those whose first
 * answer came back full and whose last page did not come back short.
 */
internal fun SearchUiState.Results.withMore(more: MorePages): SearchUiState.Results =
    copy(
        results =
            SearchResults(
                accounts = joined(first = results.accounts, next = more.accounts, key = { it.id }),
                posts = joined(first = results.posts, next = more.posts, key = { it.timelineKey }),
                hashtags = joined(first = results.hashtags, next = more.hashtags, key = { it }),
            ),
        moreTypes =
            SearchType.entries
                .filter { results.count(it) >= SEARCH_PAGE_SIZE && it !in more.exhausted }
                .toSet(),
        loadingType = more.loading,
        moreError = more.error,
    )

/** These pages with the items of [type] that [page] brought; a short page is the last one of its kind. */
private fun MorePages.withPage(
    type: SearchType,
    page: SearchResults,
): MorePages {
    val isLast = page.count(type) < SEARCH_PAGE_SIZE
    val done = copy(loading = null, exhausted = if (isLast) exhausted + type else exhausted)
    return when (type) {
        SearchType.Accounts -> {
            done.copy(accounts = joined(first = accounts, next = page.accounts, key = { it.id }))
        }

        SearchType.Posts -> {
            done.copy(posts = joined(first = posts, next = page.posts, key = { it.timelineKey }))
        }

        SearchType.Hashtags -> {
            done.copy(hashtags = joined(first = hashtags, next = page.hashtags, key = { it }))
        }
    }
}

/** [first] followed by the items of [next], keeping only the first item of each [key]. */
private fun <T> joined(
    first: List<T>,
    next: List<T>,
    key: (T) -> String,
): List<T> = (first + next).distinctBy(key)
