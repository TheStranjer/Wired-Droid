package zone.thewired.droid.core.data.notifications

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class UnreadNotificationsTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val key = SampleData.accountKey()
    private val stream = MutableSharedFlow<StreamEvent>()
    private val session = session(key, unread = 3)

    private fun session(
        account: AccountKey,
        unread: Int,
    ): FakeAccountSession =
        FakeAccountSession(account = account).apply {
            notifications.unreadCount = { Outcome.Success(unread) }
            streaming.events = { stream }
        }

    private fun TestScope.unreadNotifications(sessions: SessionProvider = SessionProvider { session }) =
        UnreadNotifications(
            sessions = sessions,
            hub = StreamHub(sessions = sessions, scope = backgroundScope),
            log = diagnostics.log,
        )

    private fun TestScope.watch(
        unread: UnreadNotifications,
        account: AccountKey = key,
    ): List<Int> {
        val seen = mutableListOf<Int>()
        backgroundScope.launch { unread.count(account).collect { seen += it } }
        runCurrent()
        return seen
    }

    private fun newNotification(id: String = "42"): StreamEvent =
        StreamEvent.NewNotification(
            Notification(
                id = id,
                type = NotificationType.Mention,
                createdAt = Instant.fromEpochSeconds(1_700_000_000),
                account = SampleData.author(),
                post = SampleData.post(),
                reaction = null,
            ),
        )

    @Test
    fun `reports the count of the server`() =
        runTest {
            val seen = watch(unreadNotifications())
            assertEquals(3, seen.last())
            assertEquals(listOf("unreadCount"), session.notifications.calls)
        }

    @Test
    fun `a streamed notification raises the count and other events do not`() =
        runTest {
            val seen = watch(unreadNotifications())
            stream.emit(newNotification())
            runCurrent()
            assertEquals(4, seen.last())
            stream.emit(StreamEvent.PostDeleted("1"))
            runCurrent()
            assertEquals(4, seen.last())
            stream.emit(newNotification(id = "43"))
            runCurrent()
            assertEquals(5, seen.last())
        }

    @Test
    fun `two watchers count each notification once`() =
        runTest {
            val unread = unreadNotifications()
            val first = watch(unread)
            val second = watch(unread)
            stream.emit(newNotification())
            runCurrent()
            assertEquals(4, first.last())
            assertEquals(4, second.last())
        }

    @Test
    fun `marking read drops the count to zero and tells the server`() =
        runTest {
            session.notifications.markRead = { Outcome.Success(Unit) }
            val unread = unreadNotifications()
            val seen = watch(unread)
            unread.markRead(key, "42")
            runCurrent()
            assertEquals(0, seen.last())
            assertEquals(listOf("unreadCount", "markRead 42"), session.notifications.calls)
        }

    @Test
    fun `a failing mark read still leaves zero`() =
        runTest {
            session.notifications.markRead = { Outcome.Failure(SessionError.NotFound) }
            val unread = unreadNotifications()
            val seen = watch(unread)
            unread.markRead(key, "42")
            runCurrent()
            assertEquals(0, seen.last())
        }

    @Test
    fun `marks the same newest notification once`() =
        runTest {
            session.notifications.markRead = { Outcome.Success(Unit) }
            val unread = unreadNotifications()
            val seen = watch(unread)
            unread.markRead(key, "42")
            runCurrent()
            assertEquals(0, seen.last())
            stream.emit(newNotification())
            runCurrent()
            assertEquals(1, seen.last())
            unread.markRead(key, "42")
            runCurrent()
            assertEquals(0, seen.last())
            assertEquals(listOf("unreadCount", "markRead 42"), session.notifications.calls)
            assertTrue(diagnostics.log.entries.any { it.message == "already marked read up to 42" })
        }

    @Test
    fun `marks again for a newer notification`() =
        runTest {
            session.notifications.markRead = { Outcome.Success(Unit) }
            val unread = unreadNotifications()
            unread.markRead(key, "42")
            unread.markRead(key, "43")
            assertEquals(listOf("markRead 42", "markRead 43"), session.notifications.calls)
        }

    @Test
    fun `tries again after a failed mark`() =
        runTest {
            session.notifications.markRead = { Outcome.Failure(SessionError.NotFound) }
            val unread = unreadNotifications()
            unread.markRead(key, "42")
            session.notifications.markRead = { Outcome.Success(Unit) }
            unread.markRead(key, "42")
            assertEquals(listOf("markRead 42", "markRead 42"), session.notifications.calls)
        }

    @Test
    fun `remembers the marker per account`() =
        runTest {
            val other = key.copy(userId = "2")
            val otherSession = session(other, unread = 7)
            session.notifications.markRead = { Outcome.Success(Unit) }
            otherSession.notifications.markRead = { Outcome.Success(Unit) }
            val unread = unreadNotifications(sessions = { if (it == key) session else otherSession })
            unread.markRead(key, "42")
            unread.markRead(other, "42")
            assertEquals(listOf("markRead 42"), session.notifications.calls)
            assertEquals(listOf("markRead 42"), otherSession.notifications.calls)
        }

    @Test
    fun `a failing count leaves zero`() =
        runTest {
            session.notifications.unreadCount = { Outcome.Failure(SessionError.NotFound) }
            val seen = watch(unreadNotifications())
            assertEquals(listOf(0), seen)
        }

    @Test
    fun `without a session the count is zero and nothing is called`() =
        runTest {
            val unread = unreadNotifications(sessions = { null })
            val seen = watch(unread)
            unread.markRead(key, "42")
            runCurrent()
            assertEquals(listOf(0), seen)
            assertEquals(emptyList(), session.notifications.calls)
        }

    @Test
    fun `keeps a separate count for each account`() =
        runTest {
            val other = key.copy(userId = "2")
            val otherSession = session(other, unread = 7)
            otherSession.notifications.markRead = { Outcome.Success(Unit) }
            val unread = unreadNotifications(sessions = { if (it == key) session else otherSession })
            val seen = watch(unread)
            val otherSeen = watch(unread, account = other)
            assertEquals(3, seen.last())
            assertEquals(7, otherSeen.last())
            unread.markRead(other, "42")
            runCurrent()
            assertEquals(3, seen.last())
            assertEquals(0, otherSeen.last())
        }

    @Test
    fun `a second watcher asks the server again`() =
        runTest {
            val unread = unreadNotifications()
            val first = watch(unread)
            val second = watch(unread)
            assertEquals(3, first.last())
            assertEquals(3, second.last())
            assertEquals(listOf("unreadCount", "unreadCount"), session.notifications.calls)
        }
}
