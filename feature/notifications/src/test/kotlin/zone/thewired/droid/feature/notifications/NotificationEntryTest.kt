package zone.thewired.droid.feature.notifications

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.protocol.session.NotificationGroup
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class NotificationEntryTest {
    private val a = SampleData.author("a")
    private val b = SampleData.author("b")
    private val post = SampleData.post("1")
    private val reaction = NotificationFixtures.reaction()
    private val latestAt = Instant.fromEpochSeconds(1_700_000_500L)

    private fun group(accounts: List<Author>): NotificationGroup =
        NotificationGroup(
            key = "reaction-1",
            type = NotificationType.Reaction,
            count = 3,
            newestId = "9",
            latestAt = latestAt,
            accounts = accounts,
            post = post,
            reaction = reaction,
        )

    @Test
    fun `a notification is a row of one`() {
        val notification = NotificationFixtures.notification(NotificationType.Mention, id = "n1")
        val row = NotificationEntry(key = "n1", notification = notification, count = 1, others = emptyList())
        assertEquals(row, notification.asEntry())
    }

    @Test
    fun `a group is led by its newest account`() {
        val led =
            Notification(
                id = "9",
                type = NotificationType.Reaction,
                createdAt = latestAt,
                account = a,
                post = post,
                reaction = reaction,
            )
        val row = NotificationEntry(key = "reaction-1", notification = led, count = 3, others = listOf(b))
        assertEquals(row, group(listOf(a, b)).asEntry())
    }

    @Test
    fun `a group without accounts is no row`() {
        assertNull(group(emptyList()).asEntry())
    }
}
