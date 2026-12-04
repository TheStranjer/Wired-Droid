package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.nowplaying.CompletedPlay
import zone.thewired.droid.core.nowplaying.RawTrack
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.time.Instant

/** The pure decisions behind a listen. */
class ListenDecisionsTest {
    @Test
    fun `makes no listen of a play without a title`() {
        val play = CompletedPlay("com.spotify.music", RawTrack(" "), 100_000, Instant.fromEpochMilliseconds(0))

        assertNull(play.toListen(AutoScrobbleSettings(), setOf("a")))
    }
}
