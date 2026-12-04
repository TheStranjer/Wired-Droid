package zone.thewired.droid.core.protocol.session

import kotlin.time.Instant

/** A post the server holds back until [at], when it publishes it. */
public data class ScheduledPost(
    /** The id the server gave the schedule. */
    val id: String,
    /** When the post goes out. */
    val at: Instant,
)
