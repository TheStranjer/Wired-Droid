package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.nowplaying.CompletedPlay
import zone.thewired.droid.core.nowplaying.RawTrack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

/** The pure decisions behind a listen. */
class ListenDecisionsTest {
    @Test
    fun `makes no listen of a play without a title`() {
        val play =
            CompletedPlay(
                player = "com.spotify.music",
                track = RawTrack(" "),
                playedMillis = 100_000,
                countedAt = Instant.fromEpochMilliseconds(0),
            )

        assertNull(play.toListen(AutoScrobbleSettings(), setOf("a")))
    }

    @Test
    fun `links a play to what its player exposed`() {
        val track = RawTrack(title = "One More Time", album = "Discovery", mediaId = "6rqhFgbbKwnb9MLmUQDhG6")

        assertEquals("https://open.spotify.com/track/6rqhFgbbKwnb9MLmUQDhG6", linkOf("com.spotify.music", track))
        assertEquals("", linkOf("some.app", track))
    }

    /** The link of the listen made when [player] played [track]. */
    private fun linkOf(
        player: String,
        track: RawTrack,
    ): String? {
        val play =
            CompletedPlay(
                player = player,
                track = track,
                playedMillis = 100_000,
                countedAt = Instant.fromEpochMilliseconds(0),
            )
        return play.toListen(AutoScrobbleSettings(), setOf("a"))?.run { draft.externalLink }
    }
}
