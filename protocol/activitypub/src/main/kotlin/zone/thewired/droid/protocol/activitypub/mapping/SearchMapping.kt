package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.protocol.activitypub.api.entity.SearchResultsEntity

/** Maps these search results to [SearchResults]; hashtags keep only their names. */
internal fun SearchResultsEntity.toSearchResults(localHost: String): SearchResults =
    SearchResults(
        accounts = accounts.map { it.toAuthor(localHost) },
        posts = statuses.map { it.toPost(localHost) },
        hashtags = hashtags.map { it.name },
    )
