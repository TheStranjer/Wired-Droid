package zone.thewired.droid.core.database.codec

import kotlinx.serialization.Serializable

/** The cached form of a reaction. */
@Serializable
internal data class CachedReaction(
    /** The emoji or shortcode. */
    val emoji: String,
    /** The URL of a custom emoji's image, or null. */
    val url: String?,
    /** The number of people who reacted. */
    val count: Int,
    /** Whether the signed-in account reacted. */
    val isMine: Boolean,
)
