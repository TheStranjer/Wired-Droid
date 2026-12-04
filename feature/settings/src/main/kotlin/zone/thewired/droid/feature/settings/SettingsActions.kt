package zone.thewired.droid.feature.settings

/** What the settings screen reports back: each thing the person can change or ask for. */
public data class SettingsActions(
    /** Applies the theme with this lowercase id. */
    val onSelectTheme: (String) -> Unit,
    /** Shows or hides avatars. */
    val onSetAvatars: (Boolean) -> Unit,
    /** Shows or hides media previews. */
    val onSetMedia: (Boolean) -> Unit,
    /** Turns push notifications on or off. */
    val onSetPush: (Boolean) -> Unit,
    /** Shares the diagnostics. */
    val onShareLogs: () -> Unit,
    /** Opens the auto-scrobble settings. */
    val onOpenAutoScrobble: () -> Unit,
)
