package zone.thewired.droid.feature.admin.log

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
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
import zone.thewired.droid.core.protocol.admin.AdminLogEntry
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Tests what the moderation log view model loads. */
@OptIn(ExperimentalCoroutinesApi::class)
class ModerationLogViewModelTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** Stands in for the main dispatcher. */
    private val dispatcher = StandardTestDispatcher()

    /** The account under test. */
    private val key = SampleData.accountKey()

    /** The session of the account. */
    private val session = FakeAccountSession(key)

    /** The newest entry. */
    private val first = AdminSamples.logEntry("1")

    /** An older entry. */
    private val second = AdminSamples.logEntry("2")

    /** Points the main dispatcher at the test one and serves one entry. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.admin.moderationLog.entries = { _, _ -> page(listOf(first)) }
    }

    /** Puts the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A page of [entries] that continues at [next]. */
    private fun page(
        entries: List<AdminLogEntry>,
        next: Cursor? = null,
    ): Outcome<Page<AdminLogEntry>> = Outcome.Success(Page(entries, next, previous = null))

    /** A view model of the test account. */
    private fun newViewModel(
        sessions: SessionProvider = SessionProvider { session },
        log: LogSink = diagnostics.log,
    ) = ModerationLogViewModel(account = key.storageKey, sessions = sessions, log = log)

    @Test
    fun `shows the whole log at first`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertNull(viewModel.search.value)
            assertEquals(listOf(first), viewModel.entries.asSnapshot())
            assertEquals(listOf("entries null null"), session.admin.moderationLog.calls)
        }

    @Test
    fun `a search narrows the log`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.searchField.setTextAndPlaceCursorAtEnd(" spammer ")
            viewModel.applySearch()
            viewModel.entries.asSnapshot()
            assertEquals("spammer", viewModel.search.value)
            assertEquals(
                "entries spammer null",
                session.admin.moderationLog.calls
                    .last(),
            )
        }

    @Test
    fun `a blank search shows all of it again`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.searchField.setTextAndPlaceCursorAtEnd("spammer")
            viewModel.applySearch()
            viewModel.searchField.setTextAndPlaceCursorAtEnd("  ")
            viewModel.applySearch()
            viewModel.entries.asSnapshot()
            assertNull(viewModel.search.value)
            assertEquals(
                "entries null null",
                session.admin.moderationLog.calls
                    .last(),
            )
        }

    @Test
    fun `pages through the log`() =
        runTest(dispatcher) {
            session.admin.moderationLog.entries = { _, cursor ->
                if (cursor == null) page(listOf(first), next = Cursor("page=2")) else page(listOf(second))
            }
            assertEquals(listOf(first, second), newViewModel().entries.asSnapshot())
            assertEquals(listOf("entries null null", "entries null page=2"), session.admin.moderationLog.calls)
        }

    @Test
    fun `a failed load shows nothing`() =
        runTest(dispatcher) {
            session.admin.moderationLog.entries = { _, _ -> Outcome.Failure(SessionError.Forbidden) }
            val shown = newViewModel().entries.asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT })
            assertTrue(shown.isEmpty())
        }

    @Test
    fun `without a session the account counts as signed out`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val shown = viewModel.entries.asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT })
            assertTrue(shown.isEmpty())
            assertTrue(
                session.admin.moderationLog.calls
                    .isEmpty(),
            )
        }

    @Test
    fun `leaves breadcrumbs without the search text`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            viewModel.searchField.setTextAndPlaceCursorAtEnd("spammer")
            viewModel.applySearch()
            viewModel.entries.asSnapshot()
            assertEquals(
                listOf(
                    "search applied: present",
                    "log page requested: start",
                    "log page arrived: 1, next absent",
                ),
                lines,
            )
        }
}
