package zone.thewired.droid.core.model

import kotlin.time.Instant

/**
 * The wrapper around a post that shows up in a timeline because someone boosted it.
 */
public data class Boost(
    /** The boost's own id, not the post's. */
    val id: String,
    /** The account that boosted the post. */
    val by: Author,
    /** When the post was boosted. */
    val createdAt: Instant,
)
