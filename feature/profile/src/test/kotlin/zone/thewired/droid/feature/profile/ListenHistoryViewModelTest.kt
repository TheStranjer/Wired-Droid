package zone.thewired.droid.feature.profile

import androidx.paging.LoadState
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.LoadErrorHandler
import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.profile.ProfileTestDoubles.FakeAppSettingsRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ListenHistoryViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val first = SampleData.scrobble(id = "a")
    private val second = SampleData.scrobble(id = "b")
    private val third = SampleData.scrobble(id = "c")
    private val appSettings = FakeAppSettingsRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.scrobbles.scrobbles = { _, cursor ->
            if (cursor == null) {
                Outcome.Success(Page(listOf(first, second), Cursor("c2"), null))
            } else {
                Outcome.Success(Page(listOf(third), null, null))
            }
        }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(
        sessions: SessionProvider = SessionProvider { session },
        log: LogSink = diagnostics.log,
    ) = ListenHistoryViewModel(
        account = key.storageKey,
        accountId = "7",
        sessions = sessions,
        log = log,
        appSettings = appSettings,
    )

    /** The error the first load of [viewModel]'s listens ended with. */
    private suspend fun loadError(viewModel: ListenHistoryViewModel): Throwable? {
        var failure: Throwable? = null
        val handler =
            LoadErrorHandler { combinedLoadStates ->
                failure = (combinedLoadStates.refresh as? LoadState.Error)?.error
                ErrorRecovery.RETURN_CURRENT_SNAPSHOT
            }
        viewModel.listens.asSnapshot(handler)
        return failure
    }

    @Test
    fun `loads the listens of the account page by page`() =
        runTest(dispatcher) {
            val shown = newViewModel().listens.asSnapshot { scrollTo(index = 2) }
            assertEquals(listOf(first, second, third), shown)
            assertTrue("scrobbles 7 null" in session.scrobbles.calls)
            assertTrue("scrobbles 7 c2" in session.scrobbles.calls)
        }

    @Test
    fun `follows the setting that names each listen's app`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            backgroundScope.launch { viewModel.sourceShown.collect {} }
            runCurrent()
            assertTrue(viewModel.sourceShown.value)
            appSettings.update { it.copy(isListenSourceShown = false) }
            runCurrent()
            assertFalse(viewModel.sourceShown.value)
        }

    @Test
    fun `fails as unauthorized without a session`() =
        runTest(dispatcher) {
            val failure = loadError(newViewModel(sessions = SessionProvider { null }))
            assertEquals(SessionError.Unauthorized, assertIs<SessionErrorException>(failure).error)
            assertEquals(emptyList(), session.scrobbles.calls)
        }

    @Test
    fun `fails with the error of the server`() =
        runTest(dispatcher) {
            val error = SessionError.Unsupported(Capability.Scrobbles)
            session.scrobbles.scrobbles = { _, _ -> Outcome.Failure(error) }
            val failure = loadError(newViewModel())
            assertEquals(error, assertIs<SessionErrorException>(failure).error)
        }

    @Test
    fun `leaves breadcrumbs for a page, a failure and a missing session`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val sink = LogSink { _, _, message -> lines += message }
            newViewModel(log = sink).listens.asSnapshot { scrollTo(index = 2) }
            session.scrobbles.scrobbles = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            assertIs<SessionErrorException>(loadError(newViewModel(log = sink)))
            assertIs<SessionErrorException>(loadError(newViewModel(sessions = SessionProvider { null }, log = sink)))
            assertTrue("page requested (first)" in lines)
            assertTrue("page requested (next)" in lines)
            assertTrue("page arrived: 2 listens, next cursor present" in lines)
            assertTrue("page arrived: 1 listens, next cursor absent" in lines)
            assertTrue(lines.any { it.startsWith("page failed:") })
            assertTrue("no session for the account" in lines)
        }
}
