package zone.thewired.droid.core.push

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.notifications.DisplayedNotifications
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.PushNotice
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.push.PushTestDoubles.MemoryDisplayed
import zone.thewired.droid.core.push.PushTestDoubles.MemoryMarks
import zone.thewired.droid.core.push.PushTestDoubles.page
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

/** Checks which notifications a catch-up shows and remembers. */
@OptIn(ExperimentalCoroutinesApi::class)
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
    private val targets = mutableListOf<PushTarget>()
    private val displayedStore = MemoryDisplayed()
    private val displayed = DisplayedNotifications(displayedStore, PushTestDoubles.fixedClock, diagnostics.log)
    private val catchUp =
        PushCatchUp(
            sessions = SessionProvider { key -> session.takeIf { key == account.key } },
            marks = marks,
            displayed = displayed,
            text = PushNoticeText(ApplicationProvider.getApplicationContext<Application>()),
            notifier = { notice, target ->
                shown += notice
                targets += target
            },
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
    fun `a lost mark does not show old notifications again`() =
        runTest {
            marks.marks[storageKey] = "2"
            session.notifications.notifications = { page("5", "4", "3", "1") }

            catchUp.catchUp(account.key)

            assertEquals(listOf<String?>("3", "4", "5"), shownIds())
        }

    @Test
    fun `a notification displayed before is not shown again`() =
        runTest {
            marks.marks[storageKey] = "1"
            displayed.record(account.key, listOf("3"))
            session.notifications.notifications = { page("3", "2") }

            catchUp.catchUp(account.key)

            assertEquals(listOf<String?>("2"), shownIds())
        }

    @Test
    fun `a notification the server says was seen is not shown`() =
        runTest {
            marks.marks[storageKey] = "1"
            val items =
                listOf(
                    PushTestDoubles.notification("3").copy(isSeen = true),
                    PushTestDoubles.notification("2").copy(isSeen = false),
                )
            session.notifications.notifications = {
                Outcome.Success(Page(items = items, next = null, previous = null))
            }

            catchUp.catchUp(account.key)

            assertEquals(listOf<String?>("2"), shownIds())
        }

    @Test
    fun `shown notifications are recorded as displayed`() =
        runTest {
            marks.marks[storageKey] = "1"
            session.notifications.notifications = { page("8", "7", "6", "5", "4", "3", "2", "1") }

            catchUp.catchUp(account.key)

            assertEquals(setOf("4", "5", "6", "7", "8"), displayed.displayed(account.key))
        }

    @Test
    fun `a catch-up evicts notifications seen on the server`() =
        runTest {
            marks.marks[storageKey] = "2"
            displayed.record(account.key, listOf("3"))
            val items =
                listOf(
                    PushTestDoubles.notification("4"),
                    PushTestDoubles.notification("3").copy(isSeen = true),
                )
            session.notifications.notifications = {
                Outcome.Success(Page(items = items, next = null, previous = null))
            }

            catchUp.catchUp(account.key)

            assertEquals(listOf<String?>("4"), shownIds())
            assertEquals(setOf("4"), displayed.displayed(account.key))
        }

    @Test
    fun `a catch-up evicts displayed notifications older than a day`() =
        runTest {
            marks.marks[storageKey] = "2"
            displayedStore.add(storageKey, listOf("1"), PushTestDoubles.fixedClock.now() - 25.hours)
            session.notifications.notifications = { page("2") }

            catchUp.catchUp(account.key)

            assertTrue(displayed.displayed(account.key).isEmpty())
        }

    @Test
    fun `the mark is the newest id by value`() =
        runTest {
            session.notifications.notifications = { page("9", "10") }

            catchUp.catchUp(account.key)

            assertEquals("10", marks.marks[storageKey])
            assertEquals(listOf<String?>("10"), shownIds())
        }

    @Test
    fun `two catch-ups at once show each notification once`() =
        runTest {
            marks.marks[storageKey] = "1"
            val answer = CompletableDeferred<Unit>()
            var isFirst = true
            session.notifications.notifications = {
                if (isFirst) {
                    isFirst = false
                    answer.await()
                }
                page("3", "2", "1")
            }

            backgroundScope.launch { catchUp.catchUp(account.key) }
            backgroundScope.launch { catchUp.catchUp(account.key) }
            runCurrent()
            // The second waits for the first to finish before it fetches anything.
            assertEquals(1, session.notifications.calls.size)
            answer.complete(Unit)
            runCurrent()

            assertEquals(2, session.notifications.calls.size)
            assertEquals(listOf<String?>("2", "3"), shownIds())
        }

    @Test
    fun `a shown notice carries its target`() =
        runTest {
            val mention =
                PushTestDoubles.notification("1").copy(
                    post = SampleData.post("4"),
                    account = SampleData.author("9"),
                )
            session.notifications.notifications = {
                Outcome.Success(Page(items = listOf(mention), next = null, previous = null))
            }

            catchUp.catchUp(account.key)

            assertEquals(listOf(PushTarget(storageKey, "4", "9")), targets)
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
