package zone.thewired.droid.core.data.connected

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Tests where [sinkSeen] puts what a reader has seen. */
class SinkSeenTest {
    /** The posts to order, each its own id. */
    private val posts = listOf("a", "b", "c", "d")

    /** A post in view for [dwell]. */
    private fun seenFor(dwell: Duration): SeenPost =
        SeenPost(firstSeenAt = Instant.fromEpochMilliseconds(0), dwell = dwell)

    /** [posts] ordered by what [seen] says. */
    private fun sunk(seen: Map<String, SeenPost>): List<String> = sinkSeen(posts = posts, id = { it }, seen = seen)

    @Test
    fun `a read post is left out`() {
        assertEquals(listOf("a", "c", "d"), sunk(mapOf("b" to seenFor(READ_DWELL))))
        assertEquals(listOf("a", "c", "d"), sunk(mapOf("b" to seenFor(9.seconds))))
    }

    @Test
    fun `a post only glanced at moves behind every unseen one`() {
        assertEquals(listOf("b", "c", "d", "a"), sunk(mapOf("a" to seenFor(3.seconds))))
    }

    @Test
    fun `the order is otherwise kept`() {
        val seen = mapOf("c" to seenFor(1.seconds), "a" to seenFor(2.seconds))

        assertEquals(listOf("b", "d", "a", "c"), sunk(seen))
    }

    @Test
    fun `nothing seen changes nothing`() {
        assertEquals(posts, sunk(emptyMap()))
    }

    @Test
    fun `a post the map does not hold stays unseen`() {
        // One seen longer ago than the window is not in the map at all.
        assertEquals(posts, sunk(mapOf("elsewhere" to seenFor(9.seconds))))
    }
}
