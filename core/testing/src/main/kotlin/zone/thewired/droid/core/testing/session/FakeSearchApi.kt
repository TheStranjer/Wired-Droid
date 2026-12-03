package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SearchApi
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** A [SearchApi] whose answers a test sets and whose calls it can read back. */
public class FakeSearchApi : SearchApi {
    /** Every call so far, e.g. `search cats`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [search]. */
    public var search: suspend (String) -> Outcome<SearchResults> = { UNSUPPORTED }

    /** The answer to [resolveAccount]. */
    public var resolveAccount: suspend (String) -> Outcome<Author> = { UNSUPPORTED }

    override suspend fun search(query: String): Outcome<SearchResults> {
        calls += "search $query"
        return search.invoke(query)
    }

    override suspend fun resolveAccount(url: String): Outcome<Author> {
        calls += "resolveAccount $url"
        return resolveAccount.invoke(url)
    }
}
