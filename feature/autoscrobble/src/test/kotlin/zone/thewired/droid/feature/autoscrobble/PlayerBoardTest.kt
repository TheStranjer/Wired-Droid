package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.nowplaying.PlaySnapshot
import zone.thewired.droid.core.nowplaying.PlayerMode
import zone.thewired.droid.core.nowplaying.RawTrack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val SPOTIFY = "com.spotify.music"

/** What [PlayerBoard] logs about the tracks it sees, and how it holds the play of a player that went away. */
class PlayerBoardTest {
    private val log = AutoScrobbleFixtures.RecordingLog()

    /** The time the board reads. */
    private var time = Instant.fromEpochMilliseconds(0)

    /** A clock that reads [time]. */
    private val clock =
        object : Clock {
            override fun now(): Instant = time
        }
    private val board = PlayerBoard(clock = clock, log = log)

    /** Settings under which one account takes the player. */
    private val settings = AutoScrobbleSettings(accountPlayers = mapOf("a" to setOf(SPOTIFY)))

    private fun see(track: RawTrack?) {
        board.see(PlaySnapshot(player = SPOTIFY, track = track, isPlaying = true))
    }

    /** Lets the board decide by [by], which must count nothing. */
    private fun arbitrate(by: AutoScrobbleSettings = settings) {
        assertTrue(board.arbitrate(settings = by, signedIn = setOf("a")).isEmpty())
    }

    /** The log lines about a player going away or coming back. */
    private fun absences(): List<String> = log.lines.filter { "gone" in it || "back" in it }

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

    @Test
    fun `says when a player is gone and back`() {
        see(AutoScrobblerHarness.song)
        arbitrate()

        board.leave(SPOTIFY)
        see(null)
        see(AutoScrobblerHarness.song)

        val expected =
            listOf(
                "Info NowPlaying: $SPOTIFY gone; holding its play for 300 s",
                "Info NowPlaying: $SPOTIFY back; play kept",
            )
        assertEquals(expected, absences())
    }

    @Test
    fun `ends the play of a player that did not come back`() {
        see(RawTrack("Radio", lengthMillis = null))
        arbitrate()
        time += 40.seconds
        board.leave(SPOTIFY)
        arbitrate()

        time += 100.seconds
        assertEquals(200_000L, board.millisUntilDue())
        assertTrue(board.check().isEmpty())
        time += 250.seconds
        assertEquals(0L, board.millisUntilDue())
        val ended = board.check()

        assertEquals(listOf(40_000L), ended.map { it.playedMillis })
        assertNull(board.millisUntilDue())
        assertEquals("Info NowPlaying: $SPOTIFY did not come back; play ended", absences().last())
    }

    @Test
    fun `holds nothing for a player without a play`() {
        see(AutoScrobblerHarness.song)

        board.leave(SPOTIFY)

        assertNull(board.millisUntilDue())
        assertEquals(emptyList(), absences())
    }

    @Test
    fun `drops a held play whose app is no longer allowed`() {
        see(RawTrack("Radio", lengthMillis = null))
        arbitrate()
        time += 40.seconds
        board.leave(SPOTIFY)

        arbitrate(settings.copy(playerModes = mapOf(SPOTIFY to PlayerMode.Never)))

        assertNull(board.millisUntilDue())
        time += 300.seconds
        assertTrue(board.check().isEmpty())
    }

    @Test
    fun `clear forgets held plays`() {
        see(AutoScrobblerHarness.song)
        arbitrate()
        board.leave(SPOTIFY)

        board.clear()

        assertNull(board.millisUntilDue())
    }
}
