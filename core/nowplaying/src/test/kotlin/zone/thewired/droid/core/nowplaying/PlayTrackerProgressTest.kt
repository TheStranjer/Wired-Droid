package zone.thewired.droid.core.nowplaying

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** What [PlayTracker] reports of a play's progress, and how it carries a kept one on. */
class PlayTrackerProgressTest {
    /** The time the tracker reads. */
    private val clock = FakeClock()

    /** The tracker under test. */
    private val tracker = PlayTracker("p", clock)

    /** A track that counts after 100 s. */
    private val song = RawTrack("Duvet", "bôa", lengthMillis = 200_000)

    /** A track other than [song]. */
    private val other = RawTrack("Long", "x", lengthMillis = 600_000)

    @Test
    fun `there is no progress before any track`() {
        assertNull(tracker.progress())
    }

    @Test
    fun `is playing only while a stretch of playing runs`() {
        assertFalse(tracker.isPlaying)

        feed(playing(song))
        assertTrue(tracker.isPlaying)
        feed(paused(song))
        assertFalse(tracker.isPlaying)

        feed(playing(song))
        tracker.hold()
        assertFalse(tracker.isPlaying)
    }

    @Test
    fun `progress includes the running stretch without closing it`() {
        feed(playing(song))
        clock.advance(60_000)

        assertEquals(progress(played = 60_000), tracker.progress())
        assertEquals(progress(played = 60_000), tracker.progress())
        assertEquals(40_000L, tracker.millisUntilDue())
    }

    @Test
    fun `progress of a paused play leaves out the pause`() {
        feed(playing(song))
        clock.advance(60_000)
        feed(paused(song))
        clock.advance(600_000)

        assertEquals(progress(played = 60_000), tracker.progress())
    }

    @Test
    fun `a resumed play is paused and carries on`() {
        tracker.resume(progress(played = 60_000))
        clock.advance(600_000)
        assertEquals(progress(played = 60_000), tracker.progress())
        assertNull(tracker.millisUntilDue())

        feed(playing(song))
        clock.advance(40_000)

        assertEquals(listen(song, 100_000), tracker.check())
    }

    @Test
    fun `a resumed counted play does not count again`() {
        tracker.resume(progress(played = 100_000, isCounted = true))
        feed(playing(song))
        assertNull(tracker.millisUntilDue())
        clock.advance(200_000)

        assertNull(tracker.check())
        assertNull(tracker.stop())
    }

    @Test
    fun `resuming forgets the last position`() {
        feed(playing(song, position = 150_000))

        tracker.resume(progress(played = 100_000, isCounted = true))
        feed(playing(song, position = 1_000))

        assertNull(tracker.millisUntilDue())
    }

    @Test
    fun `another track ends the resumed play`() {
        tracker.resume(progress(played = 60_000))

        assertNull(tracker.update(playing(other)))
        assertEquals(PlayProgress(other, 0, false), tracker.progress())
    }

    /** Has the tracker take in [snapshot] where the test does not care whether that counted a play. */
    private fun feed(snapshot: PlaySnapshot) {
        val _ = tracker.update(snapshot)
    }

    /** The progress of [song] after [played] milliseconds. */
    private fun progress(
        played: Long,
        isCounted: Boolean = false,
    ) = PlayProgress(song, played, isCounted)

    /** A report of [track] playing at [position]. */
    private fun playing(
        track: RawTrack,
        position: Long? = null,
    ) = PlaySnapshot(player = "p", track = track, isPlaying = true, positionMillis = position)

    /** A report of [track] paused. */
    private fun paused(track: RawTrack) = PlaySnapshot(player = "p", track = track, isPlaying = false)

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
