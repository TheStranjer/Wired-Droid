package zone.thewired.droid.feature.admin.announcements

import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.protocol.admin.AdminAnnouncement
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Tests what the announcements view model loads and deletes. */
@OptIn(ExperimentalCoroutinesApi::class)
class AnnouncementsViewModelTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The dispatcher that stands in for the main one. */
    private val dispatcher = StandardTestDispatcher()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** The announcement the server has. */
    private val first = AdminSamples.announcement("1")

    /** Points the main dispatcher at the test one and serves one announcement. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.admin.announcements.announcements = { page(listOf(first)) }
    }

    /** Puts the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A page of [announcements] that continues at [next]. */
    private fun page(
        announcements: List<AdminAnnouncement>,
        next: Cursor? = null,
    ): Outcome<Page<AdminAnnouncement>> = Outcome.Success(Page(announcements, next, previous = null))

    /** A view model of the test account. */
    private fun newViewModel(sessions: SessionProvider = SessionProvider { session }) =
        AnnouncementsViewModel(account = key.storageKey, sessions = sessions, log = diagnostics.log)

    @Test
    fun `lists the announcements`() =
        runTest(dispatcher) {
            assertEquals(listOf(first), newViewModel().announcements.asSnapshot())
            assertEquals(listOf("announcements null"), session.admin.announcements.calls)
        }

    @Test
    fun `pages through announcements`() =
        runTest(dispatcher) {
            val second = AdminSamples.announcement("2")
            session.admin.announcements.announcements = { cursor ->
                if (cursor == null) page(listOf(first), next = Cursor("offset=20")) else page(listOf(second))
            }
            assertEquals(listOf(first, second), newViewModel().announcements.asSnapshot())
            assertEquals(
                listOf("announcements null", "announcements offset=20"),
                session.admin.announcements.calls,
            )
        }

    @Test
    fun `a failed load shows nothing`() =
        runTest(dispatcher) {
            session.admin.announcements.announcements = { Outcome.Failure(SessionError.Forbidden) }
            val shown = newViewModel().announcements.asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT })
            assertTrue(shown.isEmpty())
        }

    @Test
    fun `deletes an announcement and lists again`() =
        runTest(dispatcher) {
            session.admin.announcements.delete = { Outcome.Success(Unit) }
            val viewModel = newViewModel()
            viewModel.announcements.asSnapshot()
            viewModel.delete("1")
            assertTrue(viewModel.state.value.isBusy)
            runCurrent()
            viewModel.announcements.asSnapshot()
            assertEquals(
                listOf("announcements null", "delete 1", "announcements null"),
                session.admin.announcements.calls,
            )
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `a failed delete shows the error until dismissed`() =
        runTest(dispatcher) {
            session.admin.announcements.delete = { Outcome.Failure(SessionError.Forbidden) }
            val viewModel = newViewModel()
            viewModel.delete("1")
            runCurrent()
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isBusy)
            viewModel.dismissError()
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `a second delete while busy is ignored`() =
        runTest(dispatcher) {
            session.admin.announcements.delete = { Outcome.Success(Unit) }
            val viewModel = newViewModel()
            viewModel.delete("1")
            viewModel.delete("2")
            runCurrent()
            assertEquals(listOf("delete 1"), session.admin.announcements.calls)
        }

    @Test
    fun `without a session the account counts as signed out`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val shown = viewModel.announcements.asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT })
            viewModel.delete("1")
            runCurrent()
            assertTrue(shown.isEmpty())
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            assertTrue(
                session.admin.announcements.calls
                    .isEmpty(),
            )
        }
}
