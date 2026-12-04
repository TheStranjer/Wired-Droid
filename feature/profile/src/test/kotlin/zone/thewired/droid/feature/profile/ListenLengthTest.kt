package zone.thewired.droid.feature.profile

import kotlin.test.Test
import kotlin.test.assertEquals

class ListenLengthTest {
    @Test
    fun `formats lengths`() {
        assertEquals("3:34", formatLength(214_000L))
        assertEquals("0:59", formatLength(59_999L))
        assertEquals("1:02:03", formatLength(3_723_000L))
        assertEquals("0:00", formatLength(0L))
    }
}
