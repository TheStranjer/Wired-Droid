package zone.thewired.droid.feature.media

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType

/** Attachments for the media viewer's tests. */
internal object MediaFixtures {
    /** An attachment of [type] with the id [id]; its preview and description can be left out. */
    fun attachment(
        id: String = "1",
        type: MediaType = MediaType.Image,
        description: String? = "A sample picture",
        previewUrl: String? = "https://example.com/media/$id-small.png",
    ): MediaAttachment =
        MediaAttachment(
            id = id,
            type = type,
            url = "https://example.com/media/$id",
            previewUrl = previewUrl,
            description = description,
            blurhash = null,
            width = null,
            height = null,
        )

    /**
     * A player that records what it is asked to do and does none of it, on top of a real player that it
     * releases with itself, so nothing is played or fetched.
     */
    internal class RecordingPlayer(
        private val delegate: Player,
    ) : Player by delegate {
        /** What the page asked for, in order, such as `play` or `volume 0.0`. */
        val calls: MutableList<String> = mutableListOf()

        /** Whether the page released the player. */
        var isReleased: Boolean = false
            private set

        override fun setMediaItem(mediaItem: MediaItem) {
            calls += "item ${mediaItem.localConfiguration?.run { uri.toString() }.orEmpty()}"
        }

        override fun setRepeatMode(repeatMode: Int) {
            calls += "repeat $repeatMode"
        }

        override fun setVolume(volume: Float) {
            calls += "volume $volume"
        }

        override fun prepare() {
            calls += "prepare"
        }

        override fun play() {
            calls += "play"
        }

        override fun release() {
            isReleased = true
            delegate.release()
        }
    }

    /** A [PlayerFactory] that hands out [RecordingPlayer]s and keeps them for the test to look at. */
    internal class RecordingPlayerFactory : PlayerFactory {
        /** The players made so far, in order. */
        val players: MutableList<RecordingPlayer> = mutableListOf()

        override fun create(context: Context): Player =
            RecordingPlayer(ExoPlayerFactory.create(context)).also { players += it }
    }
}
