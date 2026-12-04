package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.nowplaying.PlaySnapshot

/** Receives what the media listener sees. Called on the main thread. */
public interface PlaySnapshotSink {
    /** The listener is connected and about to report. */
    public fun onConnected()

    /** What a player reports now. */
    public fun onSnapshot(snapshot: PlaySnapshot)

    /** The player [player] has no session any more. */
    public fun onPlayerGone(player: String)

    /** Notification access is missing or was revoked: nothing can be read until the reader grants it again. */
    public fun onAccessLost()
}
