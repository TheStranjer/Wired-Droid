package zone.thewired.droid.feature.profile

import androidx.compose.runtime.Immutable
import zone.thewired.droid.core.model.Scrobble

/**
 * The listens a profile shows, as one stable value: Compose cannot tell that a plain [List] never
 * changes, so [ProfileListens] takes this wrapper to skip redrawing when they are the same.
 */
@Immutable
internal data class RecentListens(
    /** The listens, newest first; the list is never changed after it is wrapped. */
    val items: List<Scrobble>,
)
