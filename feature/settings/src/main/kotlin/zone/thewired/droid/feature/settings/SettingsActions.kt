package zone.thewired.droid.feature.settings

import zone.thewired.droid.core.datastore.ListenAgeUnit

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
    /** Shows or hides listens on posts. */
    val onSetListensShown: (Boolean) -> Unit,
    /** Hides listens older than this amount of this unit. */
    val onSetListenMaxAge: (Int, ListenAgeUnit) -> Unit,
    /** Shows or hides which app a listen was played in. */
    val onSetListenSourceShown: (Boolean) -> Unit,
    /** Saves the diagnostics to a file the person picks. */
    val onSaveLogs: () -> Unit,
    /** Shares the diagnostics as a file. */
    val onShareLogs: () -> Unit,
    /** Opens the auto-scrobble settings. */
    val onOpenAutoScrobble: () -> Unit,
    /** Leaves the settings. */
    val onBack: () -> Unit,
    /** Opens the content filters of the active account, or null when no account is active. */
    val onOpenFilters: (() -> Unit)? = null,
    /** Opens the active account's Connected timeline weights, or null where its server has none. */
    val onOpenConnected: (() -> Unit)? = null,
    /** Opens the admin panel of the active account, or null when no account is active. */
    val onOpenAdmin: (() -> Unit)? = null,
    /** Opens the accounts screen. */
    val onOpenAccounts: () -> Unit,
    /** Turns the daily check for updates on or off. */
    val onSetUpdateCheck: (Boolean) -> Unit = {},
    /** Checks for a newer release now. */
    val onCheckForUpdates: () -> Unit = {},
    /** Downloads and installs the release that is out. */
    val onInstallUpdate: () -> Unit = {},
    /** Sets the app's own text size to this percent. */
    val onSetTextScale: (Int) -> Unit = {},
)
