package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.protocol.session.TimelineKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TimelineFilterContextTest {
    @Test
    fun `the home timeline filters in the home context`() {
        assertEquals(FilterContext.Home, TimelineKind.Home.filterContext())
    }

    @Test
    fun `a list timeline filters in the home context`() {
        assertEquals(FilterContext.Home, TimelineKind.List("1", "friends").filterContext())
    }

    @Test
    fun `public timelines filter in the public context`() {
        val kinds = listOf(TimelineKind.Local, TimelineKind.Federated, TimelineKind.Hashtag("wired"))
        kinds.forEach { assertEquals(FilterContext.Public, it.filterContext()) }
    }

    @Test
    fun `connected and trending use the public filters`() {
        assertEquals(FilterContext.Public, TimelineKind.Connected.filterContext())
        assertEquals(FilterContext.Public, TimelineKind.Trending.filterContext())
    }

    @Test
    fun `bookmarks are never filtered`() {
        assertNull(TimelineKind.Bookmarks.filterContext())
    }
}
