package zone.thewired.droid.feature.search

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How long a test waits for the debounce to run out. */
private const val SETTLE_MILLIS = 350L

/** How long a slow search takes. */
private const val SLOW_SEARCH_MILLIS = 1_000L

/** Running a query again while its results stay on screen. */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelRefreshTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val found = SearchFixtures.results()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.search.search = { Outcome.Success(found) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.newViewModel(log: LogSink = diagnostics.log): SearchViewModel {
        val sessions = SessionProvider { session }
        val store = PostStore(sessions = sessions, scope = backgroundScope, log = log)
        return SearchViewModel(account = key.storageKey, sessions = sessions, store = store, log = log)
    }

    /** Collects the view model's state as a screen would, so that it searches; the latest state is `last()`. */
    private fun TestScope.collectState(viewModel: SearchViewModel): List<SearchUiState> {
        val states = mutableListOf<SearchUiState>()
        backgroundScope.launch { viewModel.state.collect { states += it } }
        runCurrent()
        return states
    }

    /** Types [text] the way the keyboard does and lets the debounce and the request run out. */
    private fun TestScope.typeAndSettle(
        viewModel: SearchViewModel,
        text: String,
    ) {
        viewModel.query.setTextAndPlaceCursorAtEnd(text)
        Snapshot.sendApplyNotifications()
        advanceTimeBy(SETTLE_MILLIS)
        runCurrent()
    }

    /** Types a query and lets the search finish, so that the results are on screen. */
    private fun TestScope.showFound(viewModel: SearchViewModel): List<SearchUiState> {
        val states = collectState(viewModel)
        typeAndSettle(viewModel, "wired")
        return states
    }

    /** Makes the next searches take [SLOW_SEARCH_MILLIS]. */
    private fun answerSlowly() {
        session.search.search = {
            delay(SLOW_SEARCH_MILLIS)
            Outcome.Success(found)
        }
    }

    @Test
    fun `refreshing keeps the results and then shows the new ones`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val states = showFound(viewModel)
            assertEquals(SearchUiState.Results(found), states.last())
            val answer = CompletableDeferred<Outcome<SearchResults>>()
            session.search.search = { answer.await() }
            viewModel.refresh()
            runCurrent()
            assertEquals(SearchUiState.Results(found, isRefreshing = true), states.last())
            answer.complete(Outcome.Success(SearchFixtures.nothing()))
            runCurrent()
            assertEquals(SearchUiState.Results(SearchFixtures.nothing()), states.last())
            assertEquals(listOf("search wired", "search wired"), session.search.calls)
        }

    @Test
    fun `a failed refresh keeps the results and says why`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            val states = showFound(viewModel)
            session.search.search = { Outcome.Failure(SessionError.Network("down")) }
            viewModel.refresh()
            runCurrent()
            assertEquals(SearchUiState.Results(found, refreshError = SessionError.Network("down")), states.last())
            assertTrue(lines.any { it.startsWith("refresh failed:") }, "lines: $lines")
        }

    @Test
    fun `refresh does nothing without results`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            advanceTimeBy(SETTLE_MILLIS)
            viewModel.refresh()
            runCurrent()
            assertEquals(emptyList(), session.search.calls)
            assertEquals(SearchUiState.Idle, states.last())
        }

    @Test
    fun `refresh does nothing once the query is cleared`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val states = showFound(viewModel)
            typeAndSettle(viewModel, "")
            viewModel.refresh()
            runCurrent()
            assertEquals(listOf("search wired"), session.search.calls)
            assertEquals(SearchUiState.Idle, states.last())
        }

    @Test
    fun `a new query after a refresh searches normally`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val states = showFound(viewModel)
            viewModel.refresh()
            runCurrent()
            answerSlowly()
            typeAndSettle(viewModel, "lain")
            assertEquals(SearchUiState.Searching, states.last())
            advanceTimeBy(SLOW_SEARCH_MILLIS)
            runCurrent()
            assertEquals(SearchUiState.Results(found), states.last())
            assertEquals(listOf("search wired", "search wired", "search lain"), session.search.calls)
        }

    @Test
    fun `a retry after a failed search still shows the progress bar`() =
        runTest(dispatcher) {
            session.search.search = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val states = showFound(viewModel)
            answerSlowly()
            viewModel.onRetry()
            runCurrent()
            assertEquals(SearchUiState.Searching, states.last())
        }
}
