package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** The answer to a search. */
@Serializable
internal data class SearchResultsEntity(
    /** The matching accounts. */
    val accounts: List<AccountEntity> = emptyList(),
    /** The matching statuses. */
    val statuses: List<StatusEntity> = emptyList(),
    /** The matching hashtags. */
    val hashtags: List<TagEntity> = emptyList(),
)
