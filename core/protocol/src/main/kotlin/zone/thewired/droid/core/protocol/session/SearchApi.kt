package zone.thewired.droid.core.protocol.session

/**
 * Searching for accounts, posts and hashtags.
 */
public interface SearchApi {
    /** What the server finds for [query]. */
    public suspend fun search(query: String): Outcome<SearchResults>
}
