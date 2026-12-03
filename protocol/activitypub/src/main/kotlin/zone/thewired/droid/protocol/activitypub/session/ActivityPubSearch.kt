package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SearchApi
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.Response
import zone.thewired.droid.protocol.activitypub.api.entity.SearchResultsEntity
import zone.thewired.droid.protocol.activitypub.mapping.toAuthor
import zone.thewired.droid.protocol.activitypub.mapping.toSearchResults

/** The path of the current search. */
private const val SEARCH_PATH = "/api/v2/search"

/** The path of the search older servers answer. */
private const val LEGACY_SEARCH_PATH = "/api/v1/search"

/** How many results of each kind a search asks for. */
private const val RESULT_LIMIT = "20"

/** How many accounts resolving an address asks for. */
private const val RESOLVE_LIMIT = "1"

/**
 * Search and address resolution through the Mastodon client API; falls back to the old path when the server
 * lacks the new one.
 */
internal class ActivityPubSearch(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
) : SearchApi {
    override suspend fun search(query: String): Outcome<SearchResults> {
        if (query.isBlank()) return Outcome.Success(SearchResults(emptyList(), emptyList(), emptyList()))
        val parameters = mapOf("q" to query, "resolve" to "true", "limit" to RESULT_LIMIT)
        val localHost = account.server.host
        return fetch(parameters).map { it.body.toSearchResults(localHost) }
    }

    override suspend fun resolveAccount(url: String): Outcome<Author> {
        val parameters = mapOf("q" to url, "resolve" to "true", "type" to "accounts", "limit" to RESOLVE_LIMIT)
        return when (val answer = fetch(parameters)) {
            is Outcome.Failure -> {
                answer
            }

            is Outcome.Success -> {
                answer.value.body.accounts
                    .firstOrNull()
                    ?.let { Outcome.Success(it.toAuthor(account.server.host)) }
                    ?: Outcome.Failure(SessionError.NotFound)
            }
        }
    }

    /** The answer of the current search path for [parameters], or of the old one when the server lacks it. */
    private suspend fun fetch(parameters: Map<String, String>): Outcome<Response<SearchResultsEntity>> {
        val current = api.get<SearchResultsEntity>(path = SEARCH_PATH, query = parameters)
        return if (current is Outcome.Failure && current.error == SessionError.NotFound) {
            api.get<SearchResultsEntity>(path = LEGACY_SEARCH_PATH, query = parameters)
        } else {
            current
        }
    }
}
