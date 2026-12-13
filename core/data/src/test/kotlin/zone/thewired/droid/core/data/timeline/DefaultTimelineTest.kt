package zone.thewired.droid.core.data.timeline

import zone.thewired.droid.core.protocol.session.TimelineKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Checks the words and timelines of the choices. */
class DefaultTimelineTest {
    @Test
    fun `every choice has its word and timeline`() {
        val expected =
            listOf(
                "home" to TimelineKind.Home,
                "local" to TimelineKind.Local,
                "federated" to TimelineKind.Federated,
                "connected" to TimelineKind.Connected,
                "trending" to TimelineKind.Trending,
            )
        assertEquals(expected, DefaultTimeline.entries.map { it.wireName to it.kind })
        DefaultTimeline.entries.forEach { assertEquals(it, DefaultTimeline.fromWire(it.wireName)) }
    }

    @Test
    fun `an unknown word names nothing`() {
        assertNull(DefaultTimeline.fromWire("x"))
        assertNull(DefaultTimeline.fromWire(null))
    }
}
