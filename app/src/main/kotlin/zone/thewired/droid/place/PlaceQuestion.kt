package zone.thewired.droid.place

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Marker

/** Whether to go to a newer place read on another device, asked of a reader who is in the middle of something. */
data class PlaceQuestion(
    /** Whose home timeline was read. */
    val account: AccountKey,
    /** The server's home marker: where "there" is. */
    val marker: Marker,
    /** The entry the marker points at, or null when it could not be fetched. */
    val post: Post?,
)
