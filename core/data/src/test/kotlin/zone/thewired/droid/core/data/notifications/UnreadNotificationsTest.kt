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
    private val evicted = mutableListOf<Triple<AccountKey, List<String>, String?>>()
    private val lines = mutableListOf<String>()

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
            log = { level, tag, message ->
                lines += message
                diagnostics.log.log(level, tag, message)
            },
            eviction = { account, items, lastReadId ->
                evicted += Triple(account, items.map { it.id }, lastReadId)
            },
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

    private fun notification(id: String): Notification =
        Notification(
            id = id,
            type = NotificationType.Mention,
            createdAt = Instant.fromEpochSeconds(1_700_000_000),
            account = SampleData.author(),
            post = SampleData.post(),
            reaction = null,
        )

    private fun newNotification(id: String = "42"): StreamEvent = StreamEvent.NewNotification(notification(id))

    // Typed here: a literal Triple with a non-null or null marker does not share the type of the recorded list.
    private fun assertEvicted(vararg expected: Triple<AccountKey, List<String>, String?>) {
        assertEquals(expected.toList(), evicted.toList())
    }

    @Test
    fun `reports the count of the server`() =
        runTest {
            val seen = watch(unreadNotifications())
            assertEquals(3, seen.last())
            assertEquals(listOf("unreadCount", "readMarker"), session.notifications.calls)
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
            assertEquals(listOf("unreadCount", "readMarker", "markRead 42"), session.notifications.calls)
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
            assertEquals(listOf("unreadCount", "readMarker", "markRead 42"), session.notifications.calls)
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
            assertEquals(
                listOf("unreadCount", "readMarker", "unreadCount", "readMarker"),
                session.notifications.calls,
            )
        }

    @Test
    fun `marking read evicts up to the marked notification`() =
        runTest {
            session.notifications.markRead = { Outcome.Success(Unit) }
            unreadNotifications().markRead(key, "42", loaded = listOf(notification("42")))
            assertEvicted(Triple(key, listOf("42"), "42"))
        }

    @Test
    fun `an already marked id is not sent again but still evicts`() =
        runTest {
            session.notifications.markRead = { Outcome.Success(Unit) }
            val unread = unreadNotifications()
            unread.markRead(key, "42")
            unread.markRead(key, "42", loaded = listOf(notification("42")))
            assertEquals(listOf("markRead 42"), session.notifications.calls)
            assertEvicted(Triple(key, emptyList(), "42"), Triple(key, listOf("42"), "42"))
        }

    @Test
    fun `a failed mark still evicts what the page shows as seen`() =
        runTest {
            session.notifications.markRead = { Outcome.Failure(SessionError.NotFound) }
            unreadNotifications().markRead(key, "42", loaded = listOf(notification("42"), notification("41")))
            assertEvicted(Triple(key, listOf("42", "41"), null))
        }

    @Test
    fun `marking read without a session evicts nothing`() =
        runTest {
            unreadNotifications(sessions = { null }).markRead(key, "42", loaded = listOf(notification("42")))
            assertEquals(emptyList(), evicted)
            assertEquals(1, lines.count { it == "mark read failed: no session" })
        }

    @Test
    fun `a refresh evicts up to the read marker`() =
        runTest {
            session.notifications.readMarker = { Outcome.Success("40") }
            val seen = watch(unreadNotifications())
            assertEquals(3, seen.last())
            assertEvicted(Triple(key, emptyList(), "40"))
            assertEquals(1, lines.count { it == "read marker: 40" })
        }

    @Test
    fun `a refresh without a marker evicts only by age`() =
        runTest {
            session.notifications.readMarker = { Outcome.Success(null) }
            unreadNotifications().refresh(key)
            assertEvicted(Triple(key, emptyList(), null))
            assertEquals(1, lines.count { it == "read marker: none" })
        }

    @Test
    fun `a refresh with a failing marker evicts only by age`() =
        runTest {
            session.notifications.readMarker = { Outcome.Failure(SessionError.NotFound) }
            unreadNotifications().refresh(key)
            assertEvicted(Triple(key, emptyList(), null))
            assertEquals(1, lines.count { it.startsWith("read marker failed: ") })
        }

    @Test
    fun `a refresh without a session evicts nothing`() =
        runTest {
            unreadNotifications(sessions = { null }).refresh(key)
            assertEquals(emptyList(), evicted)
            assertEquals(1, lines.count { it == "refresh failed: no session" })
        }

    @Test
    fun `refreshing several accounts asks each server and keeps every count`() =
        runTest {
            val other = key.copy(userId = "2")
            val otherSession = session(other, unread = 7)
            val unread = unreadNotifications(sessions = { if (it == key) session else otherSession })
            unread.refreshEach(listOf(key, other))
            assertEquals(mapOf(key to 3, other to 7), unread.all.value)
            assertEquals(listOf("unreadCount", "readMarker"), session.notifications.calls)
            assertEquals(listOf("unreadCount", "readMarker"), otherSession.notifications.calls)
            assertEquals(1, lines.count { it == "unread refresh requested for 2 accounts" })
        }

    @Test
    fun `a failing account keeps its count while the others refresh`() =
        runTest {
            val other = key.copy(userId = "2")
            val otherSession = session(other, unread = 7)
            otherSession.notifications.unreadCount = { Outcome.Failure(SessionError.NotFound) }
            val unread = unreadNotifications(sessions = { if (it == key) session else otherSession })
            unread.refreshEach(listOf(key, other))
            assertEquals(mapOf(key to 3), unread.all.value)
            assertEquals(1, lines.count { it == "refresh failed: NotFound" })
        }

    @Test
    fun `every count holds a watched account`() =
        runTest {
            session.notifications.markRead = { Outcome.Success(Unit) }
            val unread = unreadNotifications()
            val seen = watch(unread)
            assertEquals(3, seen.last())
            assertEquals(mapOf(key to 3), unread.all.value)
            unread.markRead(key, "42")
            assertEquals(mapOf(key to 0), unread.all.value)
        }
}
