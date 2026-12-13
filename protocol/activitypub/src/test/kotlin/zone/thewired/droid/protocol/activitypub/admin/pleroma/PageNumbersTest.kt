package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.session.Cursor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PageNumbersTest {
    @Test
    fun `a missing cursor is the first page`() {
        assertEquals(1, pageNumber(null))
    }

    @Test
    fun `reads the page of a cursor`() {
        assertEquals(4, pageNumber(Cursor("page=4")))
    }

    @Test
    fun `an unreadable page is the first`() {
        assertEquals(1, pageNumber(Cursor("page=x")))
    }

    @Test
    fun `there is a next page only while items remain`() {
        assertEquals(Cursor("page=2"), nextPage(1, 30, 31))
        assertNull(nextPage(1, 30, 30))
    }
}
