package zone.thewired.droid.feature.notifications

import zone.thewired.droid.core.model.PollOption
import kotlin.test.Test
import kotlin.test.assertEquals

class PollResultsTest {
    @Test
    fun `rounds a share to the nearest whole percentage`() {
        assertEquals(33, PollOption(title = "a", votesCount = 1).percentOf(total = 3))
        assertEquals(67, PollOption(title = "a", votesCount = 2).percentOf(total = 3))
        assertEquals(100, PollOption(title = "a", votesCount = 3).percentOf(total = 3))
    }

    @Test
    fun `gives no share when nobody voted`() {
        assertEquals(0, PollOption(title = "a", votesCount = 0).percentOf(total = 0))
    }

    @Test
    fun `counts hidden votes as none`() {
        assertEquals(0, PollOption(title = "a", votesCount = null).percentOf(total = 5))
    }
}
