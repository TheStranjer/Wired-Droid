package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SearchApi
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** Search through the Mastodon client API; not built yet. */
internal class ActivityPubSearch(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
) : SearchApi {
    override suspend fun search(query: String): Outcome<SearchResults> = UNSUPPORTED
}
