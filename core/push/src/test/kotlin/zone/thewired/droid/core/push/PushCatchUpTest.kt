package zone.thewired.droid.core.push

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PushNotice
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.push.PushTestDoubles.MemoryMarks
import zone.thewired.droid.core.push.PushTestDoubles.page
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Checks which notifications a catch-up shows and remembers. */
@RunWith(AndroidJUnit4::class)
class PushCatchUpTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val account = PushTestDoubles.account("1")
    private val storageKey = account.key.storageKey
    private val session = FakeAccountSession(account.key)
    private val marks = MemoryMarks()
    private val shown = mutableListOf<PushNotice>()
    private val catchUp =
        PushCatchUp(
            sessions = SessionProvider { key -> session.takeIf { key == account.key } },
            marks = marks,
            text = PushNoticeText(ApplicationProvider.getApplicationContext<Application>()),
            notifier = { notice -> shown += notice },
            log = diagnostics.log,
        )

    /** The ids of the notifications shown, in the order they were shown. */
    private fun shownIds(): List<String?> = shown.map { it.notificationId }

    @Test
    fun `the first catch-up shows only the newest and remembers it`() =
        runTest {
            session.notifications.notifications = { page("3", "2", "1") }

            catchUp.catchUp(account.key)

            assertEquals(listOf("notifications null"), session.notifications.calls)
            assertEquals(listOf<String?>("3"), shownIds())
            assertEquals("3", marks.marks[storageKey])
        }

    @Test
    fun `a later catch-up shows what is newer than the last shown, oldest first`() =
        runTest {
            marks.marks[storageKey] = "2"
            session.notifications.notifications = { page("4", "3", "2", "1") }

            catchUp.catchUp(account.key)

            assertEquals(listOf<String?>("3", "4"), shownIds())
            assertEquals("4", marks.marks[storageKey])
        }

    @Test
    fun `more than five new notifications show the five newest`() =
        runTest {
            marks.marks[storageKey] = "1"
            session.notifications.notifications = { page("8", "7", "6", "5", "4", "3", "2", "1") }

            catchUp.catchUp(account.key)

            assertEquals(listOf<String?>("4", "5", "6", "7", "8"), shownIds())
            assertEquals("8", marks.marks[storageKey])
        }

    @Test
    fun `nothing new shows nothing and keeps the newest id`() =
        runTest {
            marks.marks[storageKey] = "2"
            session.notifications.notifications = { page("2", "1") }

            catchUp.catchUp(account.key)

            assertTrue(shown.isEmpty())
            assertEquals("2", marks.marks[storageKey])
        }

    @Test
    fun `a failed fetch shows nothing and stores nothing`() =
        runTest {
            session.notifications.notifications = { Outcome.Failure(SessionError.Unauthorized) }

            catchUp.catchUp(account.key)

            assertTrue(shown.isEmpty())
            assertTrue(marks.marks.isEmpty())
        }

    @Test
    fun `an empty page shows nothing and stores nothing`() =
        runTest {
            session.notifications.notifications = { page() }

            catchUp.catchUp(account.key)

            assertTrue(shown.isEmpty())
            assertTrue(marks.marks.isEmpty())
        }

    @Test
    fun `an account without a session does nothing`() =
        runTest {
            catchUp.catchUp(PushTestDoubles.account("2").key)

            assertTrue(session.notifications.calls.isEmpty())
            assertTrue(shown.isEmpty())
            assertTrue(marks.marks.isEmpty())
        }
}
