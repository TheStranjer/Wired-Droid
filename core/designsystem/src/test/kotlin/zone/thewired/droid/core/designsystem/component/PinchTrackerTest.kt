package zone.thewired.droid.core.designsystem.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PinchTrackerTest {
    @Test
    fun `a small movement is not a pinch yet`() {
        val tracker = PinchTracker(1f) { it }
        assertNull(tracker.onZoom(1.02f))
        assertFalse(tracker.isPinching)
        assertNull(tracker.result())
    }

    @Test
    fun `spreading past the threshold scales from the start`() {
        val tracker = PinchTracker(1f) { it }
        assertNull(tracker.onZoom(1.02f))
        assertScale(1.275f, tracker.onZoom(1.25f))
        assertTrue(tracker.isPinching)
        assertScale(1.275f, tracker.result())
    }

    @Test
    fun `the snap decides the scale shown`() {
        assertScale(2f, PinchTracker(1f) { 2f }.onZoom(1.5f))
    }

    @Test
    fun `closing the fingers shrinks from the start`() {
        assertScale(0.75f, PinchTracker(1.5f) { it }.onZoom(0.5f))
    }

    /** Asserts that [actual] is a scale close to [expected]. */
    private fun assertScale(
        expected: Float,
        actual: Float?,
    ) {
        assertEquals(expected, actual ?: error("no scale"), absoluteTolerance = 0.001f)
    }
}
