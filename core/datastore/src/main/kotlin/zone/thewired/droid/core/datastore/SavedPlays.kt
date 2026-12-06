package zone.thewired.droid.core.datastore

import zone.thewired.droid.core.nowplaying.PlayProgress
import kotlin.time.Instant

/** The plays in progress as they were saved at one moment. */
public data class SavedPlays(
    /** When they were saved. */
    val savedAt: Instant,
    /** Each player's play, by package name. */
    val plays: Map<String, PlayProgress>,
)
