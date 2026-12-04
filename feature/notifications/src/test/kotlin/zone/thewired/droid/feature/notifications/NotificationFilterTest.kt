package zone.thewired.droid.feature.notifications

import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import kotlin.test.Test
import kotlin.test.assertEquals

class NotificationFilterTest {
    @Test
    fun `offers reactions only where the server has them`() {
        val without = NotificationFilter.entries - NotificationFilter.Reactions
        assertEquals(without, availableFilters(Capabilities.NONE))
        assertEquals(
            without + NotificationFilter.Reactions,
            availableFilters(Capabilities(setOf(Capability.EmojiReactions))),
        )
    }

    @Test
    fun `follows include follow requests and all is empty`() {
        assertEquals(setOf(NotificationType.Follow, NotificationType.FollowRequest), NotificationFilter.Follows.types)
        assertEquals(emptySet(), NotificationFilter.All.types)
    }
}
