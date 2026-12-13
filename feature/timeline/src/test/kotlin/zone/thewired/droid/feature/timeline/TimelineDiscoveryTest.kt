package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.TimelineKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TimelineDiscoveryTest {
    @Test
    fun `offers connected where the server ranks one`() {
        val both = Capabilities(setOf(Capability.ConnectedTimeline, Capability.TrendingPosts))
        assertEquals(TimelineKind.Connected, both.discoveryKind())
    }

    @Test
    fun `offers trending where the server only has trending posts`() {
        assertEquals(TimelineKind.Trending, Capabilities(setOf(Capability.TrendingPosts)).discoveryKind())
    }

    @Test
    fun `offers nothing elsewhere`() {
        assertNull(Capabilities.NONE.discoveryKind())
    }

    @Test
    fun `only connected and trending are discovery timelines`() {
        assertTrue(TimelineKind.Connected.isDiscovery())
        assertTrue(TimelineKind.Trending.isDiscovery())
        assertFalse(TimelineKind.Home.isDiscovery())
        assertFalse(TimelineKind.Local.isDiscovery())
        assertFalse(TimelineKind.Bookmarks.isDiscovery())
        assertFalse(TimelineKind.List("7", "friends").isDiscovery())
    }
}
