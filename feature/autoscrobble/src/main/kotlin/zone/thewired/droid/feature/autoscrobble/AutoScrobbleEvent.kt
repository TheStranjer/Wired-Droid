package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.nowplaying.PlaySnapshot

/** One thing the auto-scrobbler has to handle, in the order it happened. */
internal sealed interface AutoScrobbleEvent {
    /** The media listener connected. */
    data object Connected : AutoScrobbleEvent

    /** Notification access is missing or was revoked. */
    data object AccessLost : AutoScrobbleEvent

    /** An event about what plays, which matters only to a reader who opted in. */
    sealed interface Playback : AutoScrobbleEvent

    /** A player reported what it does now. */
    data class Seen(
        /** What it reported. */
        val snapshot: PlaySnapshot,
    ) : Playback

    /** A player has no session any more. */
    data class Gone(
        /** Its package name. */
        val player: String,
    ) : Playback

    /** The reader picked the player that counts. */
    data class Chosen(
        /** Its package name. */
        val player: String,
    ) : Playback

    /** A play may be due to count now. */
    data object Tick : Playback

    /** The reader turned auto-scrobble on. */
    data object OptedIn : Playback
}
