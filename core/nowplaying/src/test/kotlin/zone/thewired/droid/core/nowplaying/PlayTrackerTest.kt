package zone.thewired.droid.core.nowplaying

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** When [PlayTracker] says a play counted. */
class PlayTrackerTest {
    /** The time the tracker reads. */
    private val clock = FakeClock()

    /** The tracker under test. */
    private val tracker = PlayTracker("p", clock)

    /** A track that counts after 100 s. */
    private val song = RawTrack("Duvet", "bôa", lengthMillis = 200_000)

    /** A track long enough to count after four minutes. */
    private val long = RawTrack("Long", "x", lengthMillis = 600_000)

    /** A track too short to ever count. */
    private val short = RawTrack("Jingle", lengthMillis = 30_000)

    /** A track of unknown length. */
    private val live = RawTrack("Radio", lengthMillis = null)

    @Test
    fun `counts a song after half its length`() {
        assertNull(tracker.update(playing(song)))
        clock.advance(99_000)
        assertNull(tracker.check())
        clock.advance(1_000)

        assertEquals(listen(song, 100_000), tracker.check())
        assertNull(tracker.check())
        assertNull(tracker.millisUntilDue())
    }

    @Test
    fun `counts a long track after four minutes`() {
        feed(playing(long))
        clock.advance(239_000)
        assertNull(tracker.check())
        clock.advance(1_000)

        assertEquals(listen(long, 240_000), tracker.check())
    }

    @Test
    fun `never counts a track of 30 seconds or less`() {
        feed(playing(short))
        assertNull(tracker.millisUntilDue())
        clock.advance(600_000)

        assertNull(tracker.check())
        assertNull(tracker.stop())
    }

    @Test
    fun `does not count paused time`() {
        feed(playing(song))
        clock.advance(60_000)
        feed(paused(song))
        assertNull(tracker.millisUntilDue())
        clock.advance(600_000)
        assertNull(tracker.check())
        feed(playing(song))

        assertEquals(40_000L, tracker.millisUntilDue())
        clock.advance(40_000)
        assertEquals(listen(song, 100_000), tracker.check())
    }

    @Test
    fun `counts a play that became due when the player reports it`() {
        feed(playing(song))
        clock.advance(120_000)

        assertEquals(0L, tracker.millisUntilDue())
        assertEquals(listen(song, 120_000), tracker.update(paused(song)))
    }

    @Test
    fun `does not count remote playback`() {
        val remote = PlaySnapshot(player = "p", track = song, isPlaying = true, isRemote = true)
        feed(remote)
        clock.advance(600_000)

        assertNull(tracker.update(remote))
        assertNull(tracker.check())
        assertNull(tracker.millisUntilDue())
    }

    @Test
    fun `a metadata refresh is not a new play`() {
        feed(playing(song))
        clock.advance(60_000)
        feed(playing(song.copy(lengthMillis = 210_000)))

        assertEquals(105_000L - 60_000L, tracker.millisUntilDue())
    }

    @Test
    fun `a skip loses the play`() {
        feed(playing(song))
        clock.advance(60_000)

        assertNull(tracker.update(playing(long)))
        assertEquals(240_000L, tracker.millisUntilDue())
    }

    @Test
    fun `counts an unknown length when it ends after 30 seconds`() {
        feed(playing(live))
        clock.advance(31_000)

        assertEquals(listen(live, 31_000), tracker.update(playing(song)))
        assertEquals(100_000L, tracker.millisUntilDue())
    }

    @Test
    fun `does not count an unknown length that ends before 30 seconds`() {
        feed(playing(live))
        clock.advance(29_000)

        assertNull(tracker.update(playing(song)))
    }

    @Test
    fun `counts an unknown length after four minutes`() {
        feed(playing(live))
        clock.advance(240_000)

        assertEquals(listen(live, 240_000), tracker.check())
        assertNull(tracker.stop())
    }

    @Test
    fun `counts a restart as a new listen`() {
        feed(playing(song, position = 0))
        clock.advance(100_000)
        assertEquals(listen(song, 100_000), tracker.update(playing(song, position = 100_000)))
        clock.advance(50_000)
        assertNull(tracker.update(playing(song, position = 150_000)))
        assertNull(tracker.update(playing(song, position = 1_000)))
        clock.advance(100_000)

        assertEquals(listen(song, 100_000), tracker.check())
    }

    @Test
    fun `a small seek back is not a restart`() {
        countSong(position = 150_000)

        feed(playing(song, position = 140_000))

        assertNull(tracker.millisUntilDue())
    }

    @Test
    fun `a short hop near the start is not a restart`() {
        countSong(position = 4_000)

        feed(playing(song, position = 1_000))

        assertNull(tracker.millisUntilDue())
    }

    @Test
    fun `an unknown position is not a restart`() {
        countSong(position = 150_000)
        feed(playing(song))
        assertNull(tracker.millisUntilDue())

        feed(playing(song, position = 1_000))

        assertNull(tracker.millisUntilDue())
    }

    @Test
    fun `seeking back before the play counted keeps its time`() {
        feed(playing(song, position = 50_000))
        clock.advance(60_000)

        feed(playing(song, position = 1_000))

        assertEquals(40_000L, tracker.millisUntilDue())
    }

    @Test
    fun `empty metadata does not end the play`() {
        feed(playing(song))
        clock.advance(60_000)
        feed(playing(null))
        feed(playing(song))
        assertEquals(40_000L, tracker.millisUntilDue())

        feed(playing(RawTrack(" ")))

        assertEquals(40_000L, tracker.millisUntilDue())
    }

    @Test
    fun `stop counts an ended unknown length`() {
        feed(playing(live))
        clock.advance(40_000)

        assertEquals(listen(live, 40_000), tracker.stop())
        assertNull(tracker.stop())
        assertNull(tracker.check())
    }

    @Test
    fun `stop does not count an unfinished song`() {
        feed(playing(song))
        clock.advance(40_000)

        assertNull(tracker.stop())
        assertNull(tracker.millisUntilDue())
    }

    @Test
    fun `stop counts a song that reached its threshold unchecked`() {
        feed(playing(song))
        clock.advance(100_000)

        assertEquals(listen(song, 100_000), tracker.stop())
    }

    @Test
    fun `a new track counts the song that reached its threshold unchecked`() {
        feed(playing(song))
        clock.advance(100_000)

        assertEquals(listen(song, 100_000), tracker.update(playing(long)))
    }

    @Test
    fun `a held play carries on without the time away`() {
        feed(playing(song))
        clock.advance(60_000)
        tracker.hold()
        clock.advance(600_000)
        assertNull(tracker.check())
        assertNull(tracker.millisUntilDue())

        feed(playing(song))
        assertEquals(40_000L, tracker.millisUntilDue())
        clock.advance(40_000)

        assertEquals(listen(song, 100_000), tracker.check())
    }

    @Test
    fun `millisUntilDue is null before anything plays`() {
        assertNull(tracker.millisUntilDue())
        assertNull(tracker.update(playing(null)))
        assertNull(tracker.millisUntilDue())
    }

    /** Has the tracker take in [snapshot] where the test does not care whether that counted a play. */
    private fun feed(snapshot: PlaySnapshot) {
        val _ = tracker.update(snapshot)
    }

    /** Plays [song] until it counts, with the player then at [position]. */
    private fun countSong(position: Long) {
        feed(playing(song))
        clock.advance(100_000)
        assertEquals(listen(song, 100_000), tracker.update(playing(song, position = position)))
    }

    /** A report of [track] playing at [position]. */
    private fun playing(
        track: RawTrack?,
        position: Long? = null,
    ) = PlaySnapshot(player = "p", track = track, isPlaying = true, positionMillis = position)

    /** A report of [track] paused at [position]. */
    private fun paused(
        track: RawTrack?,
        position: Long? = null,
    ) = PlaySnapshot(player = "p", track = track, isPlaying = false, positionMillis = position)

    /** The listen expected of [track] counting now after [played] milliseconds. */
    private fun listen(
        track: RawTrack,
        played: Long,
    ) = CompletedPlay(player = "p", track = track, playedMillis = played, countedAt = clock.now)

    /** A clock that moves only when told to. */
    private class FakeClock(
        var now: Instant = Instant.fromEpochMilliseconds(1_000_000),
    ) : Clock {
        override fun now(): Instant = now

        fun advance(millis: Long) {
            now += millis.milliseconds
        }
    }
}
