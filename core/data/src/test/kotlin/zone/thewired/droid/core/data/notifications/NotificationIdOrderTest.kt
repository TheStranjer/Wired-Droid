package zone.thewired.droid.core.data.notifications

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NotificationIdOrderTest {
    private fun assertOlder(
        older: String,
        newer: String,
    ) {
        assertTrue(NotificationIdOrder.compare(older, newer) < 0, "$older should be older than $newer")
        assertTrue(NotificationIdOrder.compare(newer, older) > 0, "$newer should be newer than $older")
    }

    @Test
    fun `orders numeric ids by value`() {
        assertOlder("9", "10")
        assertOlder("35", "183")
        assertOlder("110000000000000000000", "110000000000000000001")
    }

    @Test
    fun `orders other ids by length, then by character`() {
        assertOlder("01a2334a-0952-7728-88f4-e9bb504d8023", "01a2334a-0952-7728-88f4-e9bb504d8024")
        assertOlder("ab", "abc")
        assertEquals(0, NotificationIdOrder.compare("ab", "ab"))
        assertEquals(0, NotificationIdOrder.compare("183", "183"))
    }

    @Test
    fun `a numeric id against another kind falls back to length and characters`() {
        assertOlder("99", "abc")
        assertOlder("ab", "100")
        assertOlder("12", "ab")
    }
}
