package zone.thewired.droid.feature.search

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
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
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Handle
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
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The query side of the search: the search key, remote handles and the tabs. */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelQueryTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val second = SampleData.author("2")
    private val third = SampleData.author("3")

    /** What the slow answers finished, in order. */
    private val finished = mutableListOf<String>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.search.search = { Outcome.Success(accountsFound(second, third)) }
        session.search.resolveAccount = { Outcome.Success(third) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.newViewModel(): SearchViewModel {
        val sessions = SessionProvider { session }
        val store = PostStore(sessions = sessions, scope = backgroundScope, log = diagnostics.log)
        return SearchViewModel(account = key.storageKey, sessions = sessions, store = store, log = diagnostics.log)
    }

    /** Collects the view model's state as a screen would, so that it searches; the latest state is `last()`. */
    private fun TestScope.collectState(viewModel: SearchViewModel): List<SearchUiState> {
        val states = mutableListOf<SearchUiState>()
        backgroundScope.launch { viewModel.state.collect { states += it } }
        runCurrent()
        return states
    }

    /** Collects the view model's state as a screen would, so that it searches, and ignores what it shows. */
    private fun TestScope.observe(viewModel: SearchViewModel) {
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
    }

    /** Types [text] into the field the way the keyboard does, and lets the view model notice. */
    private fun TestScope.type(
        viewModel: SearchViewModel,
        text: String,
    ) {
        viewModel.query.setTextAndPlaceCursorAtEnd(text)
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    /** Types [text], presses the search key and lets what is due run, without letting any time pass. */
    private fun TestScope.submit(
        viewModel: SearchViewModel,
        text: String,
    ) {
        type(viewModel, text)
        viewModel.searchNow()
        runCurrent()
    }

    /** Results holding only [accounts]. */
    private fun accountsFound(vararg accounts: Author): SearchResults =
        SearchFixtures.nothing().copy(accounts = accounts.toList())

    /** The accounts of the latest state in [states]. */
    private fun List<SearchUiState>.latestAccounts() = assertIs<SearchUiState.Results>(last()).results.accounts

    @Test
    fun `the search key searches at once`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            submit(viewModel, "cats")
            assertEquals(listOf("search cats"), session.search.calls)
            assertIs<SearchUiState.Results>(states.last())
        }

    @Test
    fun `the search key and the pause send the query once`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            submit(viewModel, "cats")
            advanceTimeBy(PAST_DEBOUNCE_MILLIS)
            runCurrent()
            assertEquals(listOf("search cats"), session.search.calls)
            assertIs<SearchUiState.Results>(states.last())
        }

    @Test
    fun `the search key on a short query stays idle`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            submit(viewModel, "c")
            assertEquals(emptyList(), session.search.calls)
            assertEquals(SearchUiState.Idle, states.last())
        }

    @Test
    fun `a handle query puts the resolved account first`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            submit(viewModel, HANDLE)
            assertEquals(listOf(third, second), states.latestAccounts())
            assertTrue("resolveAccount $HANDLE" in session.search.calls, "calls: ${session.search.calls}")
        }

    @Test
    fun `a handle the server cannot resolve keeps the results`() =
        runTest(dispatcher) {
            session.search.resolveAccount = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            submit(viewModel, HANDLE)
            assertEquals(listOf(second, third), states.latestAccounts())
        }

    @Test
    fun `a resolved account not found by the search is added first`() =
        runTest(dispatcher) {
            session.search.search = { Outcome.Success(accountsFound(second)) }
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            submit(viewModel, HANDLE)
            assertEquals(listOf(third, second), states.latestAccounts())
        }

    @Test
    fun `a plain query does not resolve`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            observe(viewModel)
            submit(viewModel, "cats")
            assertEquals(listOf("search cats"), session.search.calls)
        }

    @Test
    fun `a failed search cancels the lookup`() =
        runTest(dispatcher) {
            session.search.search = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            submit(viewModel, HANDLE)
            assertEquals(SearchUiState.Failed(SessionError.NotFound), states.last())
            assertEquals(listOf("search $HANDLE"), session.search.calls)
        }

    /** Makes the search and the lookup each take [LATENCY_MILLIS] before they answer, and counts what they finish. */
    private fun slowAnswers(
        search: Outcome<SearchResults>,
        lookup: Outcome<Author>,
    ) {
        session.search.search = {
            delay(LATENCY_MILLIS)
            finished += "search"
            search
        }
        session.search.resolveAccount = {
            delay(LATENCY_MILLIS)
            finished += "lookup"
            lookup
        }
    }

    @Test
    fun `a handle is searched and looked up at once, so the wait is one`() =
        runTest(dispatcher) {
            slowAnswers(search = Outcome.Success(accountsFound(second)), lookup = Outcome.Success(third))
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            submit(viewModel, HANDLE)
            advanceTimeBy(LATENCY_MILLIS - 1)
            runCurrent()
            assertEquals(SearchUiState.Searching, states.last())
            advanceTimeBy(1)
            runCurrent()
            assertEquals(LATENCY_MILLIS, testScheduler.currentTime)
            assertEquals(listOf(third, second), states.latestAccounts())
        }

    @Test
    fun `a half-typed handle is not looked up`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            observe(viewModel)
            type(viewModel, "mint@ryon")
            advanceTimeBy(PAST_DEBOUNCE_MILLIS)
            runCurrent()
            assertEquals(listOf("search mint@ryon"), session.search.calls)
        }

    @Test
    fun `an account already in the results cancels the lookup`() =
        runTest(dispatcher) {
            val named = second.copy(handle = Handle(user = "lain", host = "wired.test"))
            slowAnswers(search = Outcome.Success(accountsFound(third, named)), lookup = Outcome.Success(third))
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            submit(viewModel, HANDLE)
            advanceTimeBy(LATENCY_MILLIS * 2)
            runCurrent()
            assertEquals(listOf(named, third), states.latestAccounts())
            assertNull(assertIs<SearchUiState.Results>(states.last()).unfoundHandle)
            assertEquals(listOf("search"), finished)
        }

    @Test
    fun `a failed lookup with no such account notes the handle`() =
        runTest(dispatcher) {
            slowAnswers(
                search = Outcome.Success(accountsFound(second)),
                lookup = Outcome.Failure(SessionError.NotFound),
            )
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            submit(viewModel, HANDLE)
            advanceTimeBy(LATENCY_MILLIS)
            runCurrent()
            val shown = assertIs<SearchUiState.Results>(states.last())
            assertEquals(Handle(user = "lain", host = "wired.test"), shown.unfoundHandle)
            assertEquals(listOf(second), shown.results.accounts)
        }

    @Test
    fun `a failed lookup with the account in the results notes nothing`() =
        runTest(dispatcher) {
            val named = second.copy(handle = Handle(user = "lain", host = "wired.test"))
            slowAnswers(search = Outcome.Success(accountsFound(named)), lookup = Outcome.Failure(SessionError.NotFound))
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            submit(viewModel, HANDLE)
            advanceTimeBy(LATENCY_MILLIS)
            runCurrent()
            assertNull(assertIs<SearchUiState.Results>(states.last()).unfoundHandle)
        }

    @Test
    fun `a newer query cancels the search and the lookup`() =
        runTest(dispatcher) {
            slowAnswers(search = Outcome.Success(accountsFound(second)), lookup = Outcome.Success(third))
            val viewModel = newViewModel()
            observe(viewModel)
            submit(viewModel, HANDLE)
            advanceTimeBy(LATENCY_MILLIS / 2)
            submit(viewModel, "cats")
            advanceTimeBy(LATENCY_MILLIS * 2)
            runCurrent()
            assertEquals(listOf("search"), finished)
            assertEquals(listOf("search $HANDLE", "resolveAccount $HANDLE", "search cats"), session.search.calls)
        }

    @Test
    fun `the tab starts at all and follows the pick`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            observe(viewModel)
            submit(viewModel, "cats")
            assertEquals(SearchTab.All, viewModel.tab.value)
            viewModel.selectTab(SearchTab.Posts)
            runCurrent()
            assertEquals(SearchTab.Posts, viewModel.tab.value)
            assertEquals(listOf("search cats"), session.search.calls)
        }
}

/** A full handle, as a reader would type it. */
private const val HANDLE = "@lain@wired.test"

/** Just longer than the pause after which the query is sent by itself. */
private const val PAST_DEBOUNCE_MILLIS = 351L

/** How long the fake server takes to answer. */
private const val LATENCY_MILLIS = 10_000L
