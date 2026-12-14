package zone.thewired.droid.feature.timeline.impressions

import zone.thewired.droid.core.protocol.session.Impression
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Tests how dwell and opened parts are measured, against a clock the test moves. */
class ImpressionTrackerTest {
    /** A clock that stands still until the test moves it. */
    private class FakeClock : Clock {
        /** What the clock says. */
        private var time = Instant.parse("2026-12-13T12:00:00Z")

        /** The moment the test has moved to. */
        override fun now(): Instant = time

        /** Moves the clock on by [duration]. */
        fun advance(duration: Duration) {
            time += duration
        }
    }

    /** The time the tracker reads. */
    private val clock = FakeClock()

    /** The tracker under test. */
    private val tracker = ImpressionTracker(clock)

    /** Lays out [items] in a viewport from 0 to 1000. */
    private fun layout(vararg items: VisibleItem) {
        tracker.onLayout(items.toList(), 0, 1000)
    }

    /** A post [id] wholly on screen. */
    private fun shown(id: String) = VisibleItem(id, 0, 100)

    @Test
    fun `a post half on screen counts from when it appeared until it left`() {
        layout(shown("A"))
        clock.advance(1.seconds)
        layout(shown("A"))
        clock.advance(1.seconds)
        layout()
        clock.advance(1.seconds)
        assertEquals(listOf(Impression("A", 2000)), tracker.drain())
    }

    @Test
    fun `a post less than half on screen does not count`() {
        tracker.onLayout(listOf(VisibleItem("A", 0, 100)), 60, 1000)
        clock.advance(2.seconds)
        assertEquals(emptyList(), tracker.drain())
    }

    @Test
    fun `exactly half on screen counts`() {
        tracker.onLayout(listOf(VisibleItem("A", 0, 100)), 50, 1000)
        clock.advance(2.seconds)
        assertEquals(listOf(Impression("A", 2000)), tracker.drain())
    }

    @Test
    fun `an item of no height never counts`() {
        layout(VisibleItem("A", 10, 0))
        clock.advance(2.seconds)
        assertEquals(emptyList(), tracker.drain())
    }

    @Test
    fun `time in the background does not count`() {
        layout(shown("A"))
        clock.advance(1.seconds)
        tracker.onForeground(false)
        clock.advance(9.seconds)
        tracker.onForeground(true)
        clock.advance(1.seconds)
        assertEquals(listOf(Impression("A", 2000)), tracker.drain())
    }

    @Test
    fun `a post laid out in the background counts once the app is in front`() {
        tracker.onForeground(false)
        layout(shown("A"))
        clock.advance(5.seconds)
        assertEquals(emptyList(), tracker.drain())
        tracker.onForeground(true)
        clock.advance(1.seconds)
        assertEquals(listOf(Impression("A", 1000)), tracker.drain())
    }

    @Test
    fun `a post still on screen reports what it has and keeps counting`() {
        layout(shown("A"))
        clock.advance(1.seconds)
        assertEquals(listOf(Impression("A", 1000)), tracker.drain())
        clock.advance(1.seconds)
        assertEquals(listOf(Impression("A", 1000)), tracker.drain())
    }

    @Test
    fun `short looks wait until they add up`() {
        layout(shown("A"))
        clock.advance(300.milliseconds)
        layout()
        assertEquals(emptyList(), tracker.drain())
        layout(shown("A"))
        clock.advance(300.milliseconds)
        layout()
        assertEquals(listOf(Impression("A", 600)), tracker.drain())
    }

    @Test
    fun `drain takes another minimum when asked`() {
        layout(shown("B"), shown("A"))
        clock.advance(100.milliseconds)
        assertEquals(listOf(Impression("A", 100), Impression("B", 100)), tracker.drain(100))
    }

    @Test
    fun `dwell is capped at an hour`() {
        layout(shown("A"))
        clock.advance(2.hours)
        assertEquals(listOf(Impression("A", MAX_DWELL_MILLIS)), tracker.drain())
    }

    @Test
    fun `what the reader opened goes with the impression`() {
        layout(shown("A"))
        tracker.markOpened("A", OpenedPart.Thread)
        tracker.markOpened("A", OpenedPart.Link)
        clock.advance(1.seconds)
        val expected = Impression(postId = "A", dwellMillis = 1000, isThreadOpened = true, isLinkOpened = true)
        assertEquals(listOf(expected), tracker.drain())
        clock.advance(1.seconds)
        assertEquals(listOf(Impression("A", 1000)), tracker.drain())
    }

    @Test
    fun `opened media and profile go with the impression`() {
        layout(shown("A"))
        tracker.markOpened("A", OpenedPart.Media)
        tracker.markOpened("A", OpenedPart.Profile)
        clock.advance(1.seconds)
        val expected = Impression(postId = "A", dwellMillis = 1000, isMediaOpened = true, isProfileOpened = true)
        assertEquals(listOf(expected), tracker.drain())
    }

    @Test
    fun `a post opened but never seen is not reported`() {
        tracker.markOpened("A", OpenedPart.Thread)
        clock.advance(1.seconds)
        assertEquals(emptyList(), tracker.drain())
    }

    @Test
    fun `going to the background twice changes nothing`() {
        layout(shown("A"))
        clock.advance(1.seconds)
        tracker.onForeground(false)
        clock.advance(1.seconds)
        tracker.onForeground(false)
        clock.advance(1.seconds)
        assertEquals(listOf(Impression("A", 1000)), tracker.drain())
    }
}
