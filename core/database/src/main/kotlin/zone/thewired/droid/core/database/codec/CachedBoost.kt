package zone.thewired.droid.core.database.codec

import kotlinx.serialization.Serializable

/** The cached form of a boost. */
@Serializable
internal data class CachedBoost(
    /** The boost's own id. */
    val id: String,
    /** The account that boosted. */
    val by: CachedAuthor,
    /** When the post was boosted, as ISO 8601 text. */
    val createdAt: String,
)
