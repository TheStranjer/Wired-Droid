package zone.thewired.droid.core.database.codec

import kotlinx.serialization.Serializable

/** The cached form of a poll's choice. */
@Serializable
internal data class CachedPollOption(
    /** The text of the choice. */
    val title: String,
    /** The number of votes, or null while hidden. */
    val votesCount: Int?,
)
