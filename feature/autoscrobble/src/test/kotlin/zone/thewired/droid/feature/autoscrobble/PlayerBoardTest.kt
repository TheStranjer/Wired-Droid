package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.nowplaying.PlaySnapshot
import zone.thewired.droid.core.nowplaying.RawTrack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

private const val SPOTIFY = "com.spotify.music"

/** What [PlayerBoard] logs about the tracks it sees. */
class PlayerBoardTest {
    private val log = AutoScrobbleFixtures.RecordingLog()
    private val board = PlayerBoard(clock = Clock.System, log = log)

    private fun see(track: RawTrack?) {
        board.see(PlaySnapshot(player = SPOTIFY, track = track, isPlaying = true))
    }

    @Test
    fun `says once per track that it is too short to count`() {
        val short = RawTrack("Jingle", lengthMillis = 20_000)

        repeat(3) { see(short) }

        assertEquals(listOf("Info NowPlaying: $SPOTIFY: too short to count (20000 ms)"), log.lines.toList())
    }

    @Test
    fun `says nothing about a track long enough, or none`() {
        see(RawTrack("Duvet", lengthMillis = 200_000))
        see(null)

        assertEquals(emptyList(), log.lines.toList())
    }
}
