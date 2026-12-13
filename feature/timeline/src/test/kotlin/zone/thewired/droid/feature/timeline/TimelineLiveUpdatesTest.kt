package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.protocol.session.TimelineKind
import kotlin.test.Test
import kotlin.test.assertTrue

class TimelineLiveUpdatesTest {
    @Test
    fun `a list timeline is switchable`() {
        assertTrue(TimelineKind.List("7", "friends").isSwitchable())
    }

    @Test
    fun `the discovery timelines are switchable`() {
        assertTrue(TimelineKind.Connected.isSwitchable())
        assertTrue(TimelineKind.Trending.isSwitchable())
    }
}
