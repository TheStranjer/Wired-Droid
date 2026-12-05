package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.nowplaying.PlayerMode

/** What the auto-scrobble settings screen reports back: each thing the reader can change or ask for. */
internal data class AutoScrobbleSettingsActions(
    /** Turns auto-scrobble on or off. */
    val onSetEnabled: (Boolean) -> Unit,
    /** Opens the system's notification access settings. */
    val onOpenAccess: () -> Unit,
    /** Opens the app's info page. */
    val onOpenAppInfo: () -> Unit,
    /** Checks the media listener again, and asks the system to start it when it is down. */
    val onRecheck: () -> Unit,
    /** Opens the system's battery optimization list. */
    val onOpenBatterySettings: () -> Unit,
    /** Opens MIUI's autostart page, or app info where it can't be opened. */
    val onOpenAutostart: () -> Unit,
    /** Turns the keep-listening service on or off. */
    val onSetKeptListening: (Boolean) -> Unit,
    /** Sets whether the reader picks between competing players. */
    val onSetBypassed: (Boolean) -> Unit,
    /** Sets who sees listens. */
    val onSelectVisibility: (Visibility) -> Unit,
    /** Sets the mode of the app with a package name. */
    val onSetPlayerMode: (String, PlayerMode) -> Unit,
    /** Sets whether the account with a storage key takes listens. */
    val onSetAccountOn: (String, Boolean) -> Unit,
    /** Sets whether an account (storage key) takes listens from an app (package name). */
    val onSetAccountPlayer: (String, String, Boolean) -> Unit,
    /** Sends the name of an app with an account's listens, or stops. */
    val onSetAccountPlayerNamed: (String, String, Boolean) -> Unit,
)
