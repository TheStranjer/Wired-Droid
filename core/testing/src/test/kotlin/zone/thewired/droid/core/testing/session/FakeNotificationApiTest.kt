package zone.thewired.droid.core.testing.session

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.protocol.session.NotificationGroup
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeNotificationApiTest {
    private val unsupported = Outcome.Failure(SessionError.Unsupported(capability = null))
    private val session = FakeAccountSession(SampleData.accountKey())

    @Test
    fun `unread calls are unsupported and recorded by default and a test can answer them`() =
        runTest {
            assertEquals(unsupported, session.notifications.unreadCount())
            assertEquals(unsupported, session.notifications.markRead("9"))
            assertEquals(listOf("unreadCount", "markRead 9"), session.notifications.calls)

            session.notifications.unreadCount = { Outcome.Success(3) }
            session.notifications.markRead = { Outcome.Success(Unit) }

            assertEquals(Outcome.Success(3), session.notifications.unreadCount())
            assertEquals(Outcome.Success(Unit), session.notifications.markRead("9"))
        }

    @Test
    fun `grouped notifications are unsupported and recorded by default and a test can answer them`() =
        runTest {
            val kinds = setOf(NotificationType.Mention, NotificationType.Follow)
            assertEquals(unsupported, session.notifications.groupedNotifications(null))
            assertEquals(listOf("groupedNotifications null"), session.notifications.calls)
            assertEquals(unsupported, session.notifications.groupedNotifications(null, kinds))
            assertEquals("groupedNotifications null types=Follow,Mention", session.notifications.calls.last())

            val page = Page<NotificationGroup>(items = emptyList(), next = null, previous = null)
            session.notifications.groupedNotifications = { _, _ -> Outcome.Success(page) }

            assertEquals(Outcome.Success(page), session.notifications.groupedNotifications(null))
        }

    @Test
    fun `the plain list records the kinds it was asked for`() =
        runTest {
            assertEquals(unsupported, session.notifications.notifications(null, setOf(NotificationType.Mention)))

            assertEquals(listOf("notifications null types=Mention"), session.notifications.calls)
        }

    @Test
    fun `follow request calls are unsupported and recorded by default and a test can answer them`() =
        runTest {
            assertEquals(unsupported, session.notifications.followRequests(null))
            assertEquals(unsupported, session.notifications.authorizeFollowRequest("9"))
            assertEquals(unsupported, session.notifications.rejectFollowRequest("9"))
            assertEquals(
                listOf("followRequests null", "authorizeFollowRequest 9", "rejectFollowRequest 9"),
                session.notifications.calls,
            )

            val page = Page<Author>(items = emptyList(), next = null, previous = null)
            session.notifications.followRequests = { Outcome.Success(page) }
            session.notifications.authorizeFollowRequest = { Outcome.Success(Unit) }
            session.notifications.rejectFollowRequest = { Outcome.Success(Unit) }

            assertEquals(Outcome.Success(page), session.notifications.followRequests(null))
            assertEquals(Outcome.Success(Unit), session.notifications.authorizeFollowRequest("9"))
            assertEquals(Outcome.Success(Unit), session.notifications.rejectFollowRequest("9"))
        }

    @Test
    fun `the read marker is unsupported and recorded by default and a test can answer it`() =
        runTest {
            assertEquals(unsupported, session.notifications.readMarker())
            assertEquals(listOf("readMarker"), session.notifications.calls)

            session.notifications.readMarker = { Outcome.Success("7") }

            assertEquals(Outcome.Success("7"), session.notifications.readMarker())
        }
}
