package zone.thewired.droid.feature.autoscrobble

import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.PlaybackInfoBuilder
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.nowplaying.PlaySnapshot
import java.util.concurrent.CopyOnWriteArrayList

/** Controllers and fakes shared by the auto-scrobble tests. */
internal object AutoScrobbleFixtures {
    /** A controller of an app [pkg] whose session reports [title] in [state]. */
    fun controller(
        context: Context,
        pkg: String,
        title: String = "Duvet",
        state: Int = PlaybackState.STATE_PLAYING,
        isRemote: Boolean = false,
    ): MediaController {
        val controller = MediaController(context, MediaSession(context, "t").sessionToken)
        val shadow = shadowOf(controller)
        shadow.setPackageName(pkg)
        shadow.setMetadata(metadata(title))
        shadow.setPlaybackState(playbackState(state))
        if (isRemote) {
            shadow.setPlaybackInfo(
                PlaybackInfoBuilder
                    .newBuilder()
                    .setVolumeType(MediaController.PlaybackInfo.PLAYBACK_TYPE_REMOTE)
                    .build(),
            )
        }
        return controller
    }

    /** Metadata that holds only [title]. */
    fun metadata(title: String): MediaMetadata =
        MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, title).build()

    /** A playback state of [state], one second into the track. */
    fun playbackState(state: Int): PlaybackState = PlaybackState.Builder().setState(state, 1_000L, 1f).build()

    /** A sink that keeps every call, in order. */
    class RecordingSink : PlaySnapshotSink {
        /** One line per call. */
        val events: MutableList<String> = mutableListOf()

        /** Every snapshot received. */
        val snapshots: MutableList<PlaySnapshot> = mutableListOf()

        override fun onConnected() {
            events += "connected"
        }

        override fun onSnapshot(snapshot: PlaySnapshot) {
            events += "snapshot ${snapshot.player}"
            snapshots += snapshot
        }

        override fun onPlayerGone(player: String) {
            events += "gone $player"
        }

        override fun onAccessLost() {
            events += "access lost"
        }
    }

    /** A log that keeps every line as `level tag: message`. */
    class RecordingLog : LogSink {
        /** The lines written; the auto-scrobbler writes from its own threads. */
        val lines: MutableList<String> = CopyOnWriteArrayList()

        override fun log(
            level: LogLevel,
            tag: String,
            message: String,
        ) {
            lines += "$level $tag: $message"
        }
    }

    /** Sessions a test drives by hand; [listen] throws [failure] when given one. */
    class FakeSessions(
        /** What [current] answers. */
        private val active: List<MediaController> = emptyList(),
        /** What [listen] throws, if anything. */
        private val failure: SecurityException? = null,
    ) : ActiveSessions {
        /** The listener given to [listen], until [stopListening]. */
        var listener: ((List<MediaController>) -> Unit)? = null
            private set

        override fun current(): List<MediaController> = active

        override fun listen(onChange: (List<MediaController>) -> Unit) {
            failure?.let { throw it }
            listener = onChange
        }

        override fun stopListening() {
            listener = null
        }
    }
}
