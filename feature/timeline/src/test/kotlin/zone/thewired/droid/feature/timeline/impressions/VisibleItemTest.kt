package zone.thewired.droid.feature.timeline.impressions

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tests the half-on-screen rule at both edges of the viewport. */
class VisibleItemTest {
    /** Whether an item of height 100 starting at [top] is half on screen in a viewport from 100 to 1000. */
    private fun isSeen(top: Int): Boolean = VisibleItem("A", top, 100).isHalfVisible(100, 1000)

    @Test
    fun `the top edge needs half of the item below it`() {
        assertTrue(isSeen(50))
        assertFalse(isSeen(49))
    }

    @Test
    fun `the bottom edge needs half of the item above it`() {
        assertTrue(isSeen(950))
        assertFalse(isSeen(951))
    }

    @Test
    fun `an item taller than twice the viewport is never half on screen`() {
        assertFalse(VisibleItem("A", 0, 2000).isHalfVisible(100, 1000))
    }

    @Test
    fun `an item of negative height never counts`() {
        assertFalse(VisibleItem("A", 500, -1).isHalfVisible(100, 1000))
    }
}
