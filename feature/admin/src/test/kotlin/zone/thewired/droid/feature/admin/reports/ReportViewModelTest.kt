package zone.thewired.droid.feature.admin.reports

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.admin.AdminReportNote
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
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
import kotlin.time.Instant

/** Tests what the report view model loads and changes. */
@OptIn(ExperimentalCoroutinesApi::class)
class ReportViewModelTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The dispatcher that stands in for the main one. */
    private val dispatcher = StandardTestDispatcher()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** The report as the server first answers it. */
    private val open = SampleData.adminReport("1")

    /** The report once resolved. */
    private val resolved = open.copy(state = AdminReportState.Resolved)

    /** The report with one note on it. */
    private val noted =
        open.copy(
            notes =
                listOf(
                    AdminReportNote(
                        id = "n1",
                        content = "looked into it",
                        createdAt = Instant.fromEpochSeconds(0),
                        authorNickname = "user5",
                    ),
                ),
        )

    /** Points the main dispatcher at the test one and serves one report. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.admin.reports.report = { Outcome.Success(open) }
    }

    /** Puts the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model of the report "1" of the test account. */
    private fun newViewModel(
        sessions: SessionProvider = SessionProvider { session },
        log: LogSink = diagnostics.log,
    ) = ReportViewModel(account = key.storageKey, reportId = "1", sessions = sessions, log = log)

    /** A view model that has finished its first load. */
    private fun TestScope.loadedViewModel(log: LogSink = diagnostics.log): ReportViewModel {
        val viewModel = newViewModel(log = log)
        runCurrent()
        return viewModel
    }

    @Test
    fun `loads the report`() =
        runTest(dispatcher) {
            val viewModel = loadedViewModel()
            assertEquals(open, viewModel.state.value.report)
            assertFalse(viewModel.state.value.isLoading)
            assertEquals(listOf("report 1"), session.admin.reports.calls)
        }

    @Test
    fun `a failed load keeps the error and a retry loads again`() =
        runTest(dispatcher) {
            session.admin.reports.report = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = loadedViewModel()
            assertEquals(SessionError.NotFound, viewModel.state.value.error)
            assertNull(viewModel.state.value.report)
            assertFalse(viewModel.state.value.isLoading)
            session.admin.reports.report = { Outcome.Success(open) }
            viewModel.reload()
            assertTrue(viewModel.state.value.isLoading)
            runCurrent()
            assertEquals(open, viewModel.state.value.report)
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `resolving shows the resolved report`() =
        runTest(dispatcher) {
            session.admin.reports.setState = { _, _ -> Outcome.Success(resolved) }
            val viewModel = loadedViewModel()
            viewModel.setState(AdminReportState.Resolved)
            assertTrue(viewModel.state.value.isBusy)
            runCurrent()
            assertEquals(resolved, viewModel.state.value.report)
            assertFalse(viewModel.state.value.isBusy)
            assertEquals(
                "setState 1 Resolved",
                session.admin.reports.calls
                    .last(),
            )
        }

    @Test
    fun `a failed change keeps the report and shows the error`() =
        runTest(dispatcher) {
            session.admin.reports.setState = { _, _ -> Outcome.Failure(SessionError.Forbidden) }
            val viewModel = loadedViewModel()
            viewModel.setState(AdminReportState.Closed)
            runCurrent()
            assertEquals(open, viewModel.state.value.report)
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `a change while another is on its way is ignored`() =
        runTest(dispatcher) {
            session.admin.reports.setState = { _, _ -> Outcome.Success(resolved) }
            val viewModel = loadedViewModel()
            viewModel.setState(AdminReportState.Resolved)
            viewModel.setState(AdminReportState.Resolved)
            runCurrent()
            assertEquals(listOf("report 1", "setState 1 Resolved"), session.admin.reports.calls)
        }

    @Test
    fun `assigns and unassigns`() =
        runTest(dispatcher) {
            val moderator = SampleData.adminUser("5")
            session.admin.reports.assignToSelf = { Outcome.Success(open.copy(assignee = moderator)) }
            session.admin.reports.unassign = { Outcome.Success(open) }
            val viewModel = loadedViewModel()
            viewModel.assignToSelf()
            runCurrent()
            assertEquals(
                moderator,
                viewModel.state.value.report
                    ?.assignee,
            )
            viewModel.unassign()
            runCurrent()
            assertEquals(open, viewModel.state.value.report)
            assertEquals(listOf("report 1", "assignToSelf 1", "unassign 1"), session.admin.reports.calls)
        }

    @Test
    fun `adds a note and clears the draft`() =
        runTest(dispatcher) {
            session.admin.reports.addNote = { _, _ -> Outcome.Success(noted) }
            val viewModel = loadedViewModel()
            viewModel.noteDraft.setTextAndPlaceCursorAtEnd(" looked into it ")
            viewModel.addNote()
            runCurrent()
            assertEquals(noted, viewModel.state.value.report)
            assertEquals("", viewModel.noteDraft.text.toString())
            assertEquals(
                "addNote 1 looked into it",
                session.admin.reports.calls
                    .last(),
            )
        }

    @Test
    fun `a blank note is not sent`() =
        runTest(dispatcher) {
            val viewModel = loadedViewModel()
            viewModel.noteDraft.setTextAndPlaceCursorAtEnd("   ")
            viewModel.addNote()
            runCurrent()
            assertEquals(listOf("report 1"), session.admin.reports.calls)
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `a failed note keeps the draft`() =
        runTest(dispatcher) {
            session.admin.reports.addNote = { _, _ -> Outcome.Failure(SessionError.Forbidden) }
            val viewModel = loadedViewModel()
            viewModel.noteDraft.setTextAndPlaceCursorAtEnd("looked into it")
            viewModel.addNote()
            runCurrent()
            assertEquals("looked into it", viewModel.noteDraft.text.toString())
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
        }

    @Test
    fun `deletes a note`() =
        runTest(dispatcher) {
            session.admin.reports.report = { Outcome.Success(noted) }
            session.admin.reports.deleteNote = { _, _ -> Outcome.Success(open) }
            val viewModel = loadedViewModel()
            viewModel.deleteNote("n1")
            runCurrent()
            assertEquals(open, viewModel.state.value.report)
            assertEquals(
                "deleteNote 1 n1",
                session.admin.reports.calls
                    .last(),
            )
        }

    @Test
    fun `dismissing forgets the error`() =
        runTest(dispatcher) {
            session.admin.reports.report = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = loadedViewModel()
            viewModel.dismissError()
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `without a session the account counts as signed out`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            runCurrent()
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            assertTrue(
                session.admin.reports.calls
                    .isEmpty(),
            )
        }

    @Test
    fun `leaves breadcrumbs without the note's text`() =
        runTest(dispatcher) {
            session.admin.reports.addNote = { _, _ -> Outcome.Success(noted) }
            val lines = mutableListOf<String>()
            val viewModel = loadedViewModel(log = LogSink { _, _, message -> lines += message })
            viewModel.noteDraft.setTextAndPlaceCursorAtEnd("looked into it")
            viewModel.addNote()
            runCurrent()
            assertEquals(
                listOf(
                    "report load requested",
                    "report arrived: Open, 1 posts, 0 notes",
                    "add note requested",
                    "add note done: Open",
                ),
                lines,
            )
        }
}
