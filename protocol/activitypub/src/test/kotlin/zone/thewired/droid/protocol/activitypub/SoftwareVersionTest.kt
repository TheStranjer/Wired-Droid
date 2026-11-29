package zone.thewired.droid.protocol.activitypub

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SoftwareVersionTest {
    @Test
    fun `reads the leading version of real version strings`() {
        assertEquals(SoftwareVersion(1, 0, 0), SoftwareVersion.parse("1.0.0 (compatible; Pleroma 2.10.2)"))
        assertEquals(SoftwareVersion(5, 0, 0), SoftwareVersion.parse("5.0.0-rc.2"))
        assertEquals(SoftwareVersion(2, 11, 1), SoftwareVersion.parse("2.11.1-217-gaea24a97-develop"))
        assertEquals(SoftwareVersion(3, 13, 0), SoftwareVersion.parse(" 3.13"))
    }

    @Test
    fun `refuses strings that do not start with a version`() {
        listOf("", "nightly", "v4.2.0", "4").forEach { assertNull(SoftwareVersion.parse(it), it) }
    }

    @Test
    fun `orders by major, then minor, then patch`() {
        assertTrue(SoftwareVersion(4, 2, 0) < SoftwareVersion(4, 2, 1))
        assertTrue(SoftwareVersion(4, 2, 9) < SoftwareVersion(4, 3, 0))
        assertTrue(SoftwareVersion(4, 9, 9) < SoftwareVersion(5, 0, 0))
        assertEquals(0, SoftwareVersion(1, 2, 3).compareTo(SoftwareVersion(1, 2, 3)))
    }

    @Test
    fun `prints as major dot minor dot patch`() {
        assertEquals("3.10.0", SoftwareVersion(3, 10, 0).toString())
    }
}
