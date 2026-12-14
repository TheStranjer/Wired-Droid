package zone.thewired.droid.core.data.connected

import kotlin.time.Duration
import kotlin.time.Instant

/** What the phone remembers of a Connected post a reader has seen. */
public data class SeenPost(
    /** When the post was first recorded as seen. */
    val firstSeenAt: Instant,
    /** How long it has been in view altogether. */
    val dwell: Duration,
)
