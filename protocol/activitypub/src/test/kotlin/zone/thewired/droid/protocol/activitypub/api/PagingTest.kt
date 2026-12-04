package zone.thewired.droid.protocol.activitypub.api

import zone.thewired.droid.core.protocol.session.Cursor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PagingTest {
    private val base = "https://example.social/api/v1/timelines/home"

    @Test
    fun `reads the next and previous cursors, whatever the order and quoting`() {
        val headers = listOf("""<$base?min_id=2>; rel=prev""", """<$base?max_id=1&limit=20>; rel="next"""")
        assertEquals(Cursor("max_id=1&limit=20"), nextCursor(headers))
        assertEquals(Cursor("min_id=2"), previousCursor(headers))
    }

    @Test
    fun `finds no cursor without a link, a query or the right relation`() {
        assertNull(nextCursor(emptyList()))
        assertNull(nextCursor(listOf("""<$base>; rel="next"""")))
        assertNull(nextCursor(listOf("""<$base?max_id=1#top>; rel="prev"""")))
        assertEquals(Cursor("max_id=1"), nextCursor(listOf("""<$base?max_id=1#top>; rel="next"""")))
    }

    @Test
    fun `a cursor adds its parameters over the query`() {
        val query = mapOf("limit" to "20", "max_id" to "old")
        assertEquals(
            mapOf("limit" to "20", "max_id" to "100", "local" to "true"),
            query.withCursor(Cursor("max_id=100&local=true")),
        )
    }

    @Test
    fun `no cursor leaves the query alone`() {
        val query = mapOf("limit" to "20")
        assertEquals(query, query.withCursor(null))
    }

    @Test
    fun `a page query asks for twenty items`() {
        assertEquals(mapOf("limit" to "20"), pageQuery(null))
    }

    @Test
    fun `a page query carries the cursor`() {
        assertEquals(mapOf("limit" to "20", "max_id" to "100"), pageQuery(Cursor("max_id=100")))
    }
}
