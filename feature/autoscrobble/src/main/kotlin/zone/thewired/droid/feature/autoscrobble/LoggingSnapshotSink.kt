package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.nowplaying.PlaySnapshot

/** A sink that only leaves breadcrumbs in [log]; never titles or artists, which are private. */
internal class LoggingSnapshotSink(
    /** Where the breadcrumbs go. */
    private val log: LogSink,
) : PlaySnapshotSink {
    override fun onConnected() {
        note("connected")
    }

    override fun onSnapshot(snapshot: PlaySnapshot) {
        val state = if (snapshot.isPlaying) "playing" else "not playing"
        val track = if (snapshot.track == null) "no track" else "has track"
        note("snapshot ${snapshot.player}: $state, remote=${snapshot.isRemote}, $track")
    }

    override fun onPlayerGone(player: String) {
        note("gone $player")
    }

    override fun onAccessLost() {
        note("access lost")
    }

    /** Writes [message] as a debug breadcrumb. */
    private fun note(message: String) {
        log.log(level = LogLevel.Debug, tag = NOW_PLAYING_TAG, message = message)
    }
}
