package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.nowplaying.PlayerMode

/** One app in the settings. */
public data class PlayerRow(
    /** Its package name. */
    val packageName: String,
    /** Its name. */
    val label: String,
    /** Its mode now. */
    val mode: PlayerMode,
)
