package zone.thewired.droid.core.data.timeline

import zone.thewired.droid.core.model.AccountKey

/** A request to move the home timeline of an account to a place read on another device. */
public data class PlaceJump(
    /** Whose home timeline moves. */
    val account: AccountKey,
    /** The timeline entry to bring to the top of the screen. */
    val entryId: String,
    /** The version of the home marker the entry was read from. */
    val version: Long,
)
