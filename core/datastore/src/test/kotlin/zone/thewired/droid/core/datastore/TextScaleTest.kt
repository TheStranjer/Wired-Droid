package zone.thewired.droid.core.datastore

import kotlin.test.Test
import kotlin.test.assertEquals

class TextScaleTest {
    @Test
    fun `clamp rounds to the nearest step`() {
        assertEquals(75, TextScale.clamp(77))
        assertEquals(80, TextScale.clamp(78))
        assertEquals(100, TextScale.clamp(100))
    }

    @Test
    fun `clamp keeps the percent in range`() {
        assertEquals(75, TextScale.clamp(50))
        assertEquals(200, TextScale.clamp(250))
    }

    @Test
    fun `percentOf snaps a multiplier`() {
        assertEquals(125, TextScale.percentOf(1.234f))
        assertEquals(100, TextScale.percentOf(1f))
    }

    @Test
    fun `scaleOf turns a percent into a multiplier`() {
        assertEquals(1.5f, TextScale.scaleOf(150))
    }

    @Test
    fun `snapScale snaps and clamps`() {
        assertEquals(1.25f, TextScale.snapScale(1.234f))
        assertEquals(2f, TextScale.snapScale(5f))
        assertEquals(0.75f, TextScale.snapScale(0.1f))
    }
}
