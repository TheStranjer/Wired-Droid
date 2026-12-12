package zone.thewired.droid.feature.admin.reports

import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Tests what the reports view model loads. */
@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModelTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key)
    private val first = SampleData.adminReport("1")
    private val second = SampleData.adminReport("2")

    /** Points the main dispatcher at the test one and serves one report. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.admin.reports.reports = { _, _ -> page(listOf(first)) }
    }

    /** Puts the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A page of [reports] that continues at [next]. */
    private fun page(
        reports: List<AdminReport>,
        next: Cursor? = null,
    ): Outcome<Page<AdminReport>> = Outcome.Success(Page(reports, next, previous = null))

    /** A view model of the test account. */
    private fun newViewModel(
        sessions: SessionProvider = SessionProvider { session },
        log: LogSink = diagnostics.log,
    ) = ReportsViewModel(account = key.storageKey, sessions = sessions, log = log)

    @Test
    fun `starts on open reports`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(AdminReportState.Open, viewModel.filter.value)
            assertEquals(listOf(first), viewModel.reports.asSnapshot())
            assertEquals(listOf("reports Open null"), session.admin.reports.calls)
        }

    @Test
    fun `a new filter loads its reports`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.selectFilter(null)
            viewModel.reports.asSnapshot()
            assertEquals(null, viewModel.filter.value)
            assertEquals(
                "reports all null",
                session.admin.reports.calls
                    .last(),
            )
        }

    @Test
    fun `pages through reports`() =
        runTest(dispatcher) {
            session.admin.reports.reports = { _, cursor ->
                if (cursor == null) page(listOf(first), next = Cursor("page=2")) else page(listOf(second))
            }
            assertEquals(listOf(first, second), newViewModel().reports.asSnapshot())
            assertEquals(listOf("reports Open null", "reports Open page=2"), session.admin.reports.calls)
        }

    @Test
    fun `a failed load shows as an error`() =
        runTest(dispatcher) {
            session.admin.reports.reports = { _, _ -> Outcome.Failure(SessionError.Forbidden) }
            val shown = newViewModel().reports.asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT })
            assertTrue(shown.isEmpty())
        }

    @Test
    fun `without a session the account counts as signed out`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val shown = viewModel.reports.asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT })
            assertTrue(shown.isEmpty())
            assertTrue(
                session.admin.reports.calls
                    .isEmpty(),
            )
        }

    @Test
    fun `leaves breadcrumbs for a filter and its page`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            viewModel.selectFilter(AdminReportState.Closed)
            viewModel.reports.asSnapshot()
            assertEquals(
                listOf(
                    "filter selected: Closed",
                    "reports page requested: Closed, start",
                    "reports page arrived: 1, next absent",
                ),
                lines,
            )
        }
}
