package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.protocol.session.TimelineKind

/** What the timeline screen shows besides its posts. */
public data class TimelineUiState(
    /** The timeline being shown. */
    val kind: TimelineKind,
    /** How many new posts arrived on the home timeline that the list does not show yet. */
    val newCount: Int = 0,
    /** Whether the account's server keeps listens, so the other ways to post include a scrobble. */
    val isScrobbleAvailable: Boolean = false,
)
