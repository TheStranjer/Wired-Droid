package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.model.Visibility

/** What the auto-scrobble settings screen shows. */
public data class AutoScrobbleSettingsUiState(
    /** Whether auto-scrobble is on. */
    val isEnabled: Boolean = false,
    /** Where the media listener stands; null before the first check. */
    val listener: ListenerStatus? = null,
    /** Whether the reader picks between competing players each time. */
    val isPriorityBypassed: Boolean = false,
    /** Who sees listens. */
    val visibility: Visibility = Visibility.Public,
    /** Every app seen playing, except ignored ones, by name. */
    val players: List<PlayerRow> = emptyList(),
    /** Every signed-in account, in the account list's order. */
    val accounts: List<AccountRow> = emptyList(),
    /** Whether battery optimization is off for the app. */
    val isBatteryExempt: Boolean = false,
    /** Whether the phone has MIUI's autostart page. */
    val hasAutostartPage: Boolean = false,
    /** Whether the reader asked to keep listening in the background. */
    val isKeptListening: Boolean = false,
)
