package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Author

/**
 * Searching for accounts, posts and hashtags, and resolving profile addresses to accounts.
 */
public interface SearchApi {
    /** What the server finds for [query]. */
    public suspend fun search(query: String): Outcome<SearchResults>

    /**
     * One page of the results of [type] for [query], skipping the first [offset] of them; the other kinds
     * come back empty. A page holds at most [SEARCH_PAGE_SIZE] results, and a shorter page is the last.
     */
    public suspend fun searchPage(
        query: String,
        type: SearchType,
        offset: Int,
    ): Outcome<SearchResults>

    /**
     * The account whose profile lives at [url], as the signed-in account's server knows it. The server may
     * fetch a remote account it has not seen yet. Answers [SessionError.NotFound] when nothing matches.
     */
    public suspend fun resolveAccount(url: String): Outcome<Author>
}
