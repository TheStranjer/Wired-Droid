package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.model.Visibility

/** What the auto-scrobble settings screen shows. */
public data class AutoScrobbleSettingsUiState(
    /** Whether auto-scrobble is on. */
    val isEnabled: Boolean = false,
    /** Whether notification access is granted. */
    val hasAccess: Boolean = false,
    /** Whether the reader picks between competing players each time. */
    val isPriorityBypassed: Boolean = false,
    /** Who sees listens. */
    val visibility: Visibility = Visibility.Public,
)
