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
import zone.thewired.droid.core.data.interactions.PostChange
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.post.PostNavigationEvent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val post = SearchFixtures.post().copy(poll = SampleData.post("1").poll)
    private val found = SearchFixtures.results().copy(posts = listOf(post))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.search.search = { Outcome.Success(found) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.newViewModel(
        sessions: SessionProvider = SessionProvider { session },
        account: String = key.storageKey,
        log: LogSink = diagnostics.log,
        store: PostStore = PostStore(sessions = sessions, scope = backgroundScope, log = log),
    ) = SearchViewModel(account = account, sessions = sessions, store = store, log = log)

    /** Collects the view model's state as a screen would, so that it searches, and ignores what it shows. */
    private fun TestScope.observe(viewModel: SearchViewModel) {
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
    }

    /** Collects the view model's state as a screen would, so that it searches; the latest state is `last()`. */
    private fun TestScope.collectState(viewModel: SearchViewModel): List<SearchUiState> {
        val states = mutableListOf<SearchUiState>()
        backgroundScope.launch { viewModel.state.collect { states += it } }
        runCurrent()
        return states
    }

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: SearchViewModel): List<PostNavigationEvent> {
        val events = mutableListOf<PostNavigationEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** Types [text] into the field the way the keyboard does, and lets the view model notice. */
    private fun SearchViewModel.type(text: String) {
        query.setTextAndPlaceCursorAtEnd(text)
        Snapshot.sendApplyNotifications()
    }

    /** Types [text] and lets the debounce and the request run out. */
    private fun TestScope.typeAndSettle(
        viewModel: SearchViewModel,
        text: String,
    ) {
        viewModel.type(text)
        advanceTimeBy(DEBOUNCE_MILLIS)
        runCurrent()
    }

    @Test
    fun `leaves breadcrumbs for a search and a failure`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            observe(viewModel)
            typeAndSettle(viewModel, "cats")
            session.search.search = { Outcome.Failure(SessionError.NotFound) }
            typeAndSettle(viewModel, "dogs")
            assertTrue(lines.any { it.startsWith("search requested (") }, "lines: $lines")
            assertTrue(lines.any { it.startsWith("results arrived:") }, "lines: $lines")
            assertTrue(lines.any { it.startsWith("search failed:") }, "lines: $lines")
        }

    @Test
    fun `starts idle with an empty query`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            advanceTimeBy(DEBOUNCE_MILLIS)
            runCurrent()
            assertEquals("", viewModel.query.text.toString())
            assertEquals(listOf(SearchUiState.Idle), states)
            assertEquals(emptyList(), session.search.calls)
        }

    @Test
    fun `keeps the typed text as the query`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.type("cats")
            assertEquals("cats", viewModel.query.text.toString())
        }

    @Test
    fun `sends no request before the debounce and one after it`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            viewModel.type("cats")
            advanceTimeBy(DEBOUNCE_MILLIS - 1)
            runCurrent()
            assertEquals(emptyList(), session.search.calls)
            assertEquals(SearchUiState.Idle, states.last())
            advanceTimeBy(1)
            runCurrent()
            assertEquals(listOf("search cats"), session.search.calls)
            assertEquals(SearchUiState.Results(found), states.last())
        }

    @Test
    fun `sends one request for a query typed in pieces`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            observe(viewModel)
            viewModel.type("ca")
            advanceTimeBy(200)
            viewModel.type("cat")
            advanceTimeBy(200)
            viewModel.type("cats")
            advanceTimeBy(DEBOUNCE_MILLIS)
            runCurrent()
            assertEquals(listOf("search cats"), session.search.calls)
        }

    @Test
    fun `typing again cancels the request still running`() =
        runTest(dispatcher) {
            val finished = mutableListOf<String>()
            session.search.search = { query ->
                delay(SLOW_MILLIS)
                finished += query
                Outcome.Success(found)
            }
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            typeAndSettle(viewModel, "cats")
            assertEquals(SearchUiState.Searching, states.last())
            typeAndSettle(viewModel, "dogs")
            advanceTimeBy(SLOW_MILLIS)
            runCurrent()
            assertEquals(listOf("search cats", "search dogs"), session.search.calls)
            assertEquals(listOf("dogs"), finished)
            assertEquals(SearchUiState.Results(found), states.last())
        }

    @Test
    fun `leaves short queries idle`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            listOf("a", " a ", "   ", "").forEach { typeAndSettle(viewModel, it) }
            assertEquals(emptyList(), session.search.calls)
            assertEquals(SearchUiState.Idle, states.last())
        }

    @Test
    fun `goes back to idle when the query is cleared`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            typeAndSettle(viewModel, "cats")
            typeAndSettle(viewModel, "")
            assertEquals(SearchUiState.Idle, states.last())
            assertEquals(listOf("search cats"), session.search.calls)
        }

    @Test
    fun `searches for the trimmed query once`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            observe(viewModel)
            typeAndSettle(viewModel, "  cats ")
            typeAndSettle(viewModel, "cats")
            assertEquals(listOf("search cats"), session.search.calls)
        }

    @Test
    fun `shows the search as it runs`() =
        runTest(dispatcher) {
            session.search.search = {
                delay(SLOW_MILLIS)
                Outcome.Success(found)
            }
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            typeAndSettle(viewModel, "cats")
            assertEquals(SearchUiState.Searching, states.last())
            advanceTimeBy(SLOW_MILLIS)
            runCurrent()
            assertEquals(SearchUiState.Results(found), states.last())
        }

    @Test
    fun `shows results that are empty`() =
        runTest(dispatcher) {
            session.search.search = { Outcome.Success(SearchFixtures.nothing()) }
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            typeAndSettle(viewModel, "cats")
            assertEquals(SearchUiState.Results(SearchFixtures.nothing()), states.last())
        }

    @Test
    fun `shows why the search failed`() =
        runTest(dispatcher) {
            session.search.search = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            typeAndSettle(viewModel, "cats")
            assertEquals(SearchUiState.Failed(SessionError.NotFound), states.last())
        }

    @Test
    fun `fails as unauthorized when the account has no session`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val states = collectState(viewModel)
            typeAndSettle(viewModel, "cats")
            assertEquals(SearchUiState.Failed(SessionError.Unauthorized), states.last())
            assertEquals(emptyList(), session.search.calls)
        }

    @Test
    fun `fails as unauthorized when the account key is malformed`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(account = "garbage")
            val states = collectState(viewModel)
            typeAndSettle(viewModel, "cats")
            assertEquals(SearchUiState.Failed(SessionError.Unauthorized), states.last())
        }

    @Test
    fun `runs the current query again on retry`() =
        runTest(dispatcher) {
            var answers: List<Outcome<SearchResults>> =
                listOf(Outcome.Failure(SessionError.Network("down")), Outcome.Success(found))
            session.search.search = { answers.first().also { answers = answers.drop(1) } }
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            typeAndSettle(viewModel, "cats")
            assertEquals(SearchUiState.Failed(SessionError.Network("down")), states.last())
            viewModel.onRetry()
            runCurrent()
            assertEquals(listOf("search cats", "search cats"), session.search.calls)
            assertEquals(SearchUiState.Results(found), states.last())
        }

    @Test
    fun `retrying without a query searches for nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val states = collectState(viewModel)
            advanceTimeBy(DEBOUNCE_MILLIS)
            viewModel.onRetry()
            runCurrent()
            assertEquals(emptyList(), session.search.calls)
            assertEquals(SearchUiState.Idle, states.last())
        }

    /** Types a query and lets the search finish, so that the found posts are on screen. */
    private fun TestScope.showFound(viewModel: SearchViewModel): List<SearchUiState> {
        val states = collectState(viewModel)
        typeAndSettle(viewModel, "cats")
        return states
    }

    /** The posts of the latest state in [states]. */
    private fun List<SearchUiState>.latestPosts() = (last() as SearchUiState.Results).results.posts

    @Test
    fun `shows a favourite at once through the overrides`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, favourite ->
                Outcome.Success(post.copy(isFavourited = favourite, favouritesCount = 9))
            }
            val viewModel = newViewModel()
            val states = showFound(viewModel)
            viewModel.onPostAction(post, PostAction.ToggleFavourite)
            runCurrent()
            assertEquals(listOf(true), states.latestPosts().map { it.isFavourited })
            assertEquals(9, states.latestPosts().first().favouritesCount)
            assertEquals(listOf("setFavourite ${post.id} true"), session.interactions.calls)
        }

    @Test
    fun `a fresh search replaces a settled change`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, favourite ->
                Outcome.Success(post.copy(isFavourited = favourite, favouritesCount = 9))
            }
            val viewModel = newViewModel()
            val states = showFound(viewModel)
            viewModel.onPostAction(post, PostAction.ToggleFavourite)
            runCurrent()
            assertEquals(9, states.latestPosts().first().favouritesCount)
            session.search.search = { Outcome.Success(found.copy(posts = listOf(post.copy(favouritesCount = 42)))) }
            viewModel.onRetry()
            runCurrent()
            assertEquals(42, states.latestPosts().first().favouritesCount)
        }

    @Test
    fun `shows a change made on another screen`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, favourite ->
                Outcome.Success(post.copy(isFavourited = favourite))
            }
            val store =
                PostStore(sessions = SessionProvider { session }, scope = backgroundScope, log = diagnostics.log)
            val viewModel = newViewModel(store = store)
            val states = showFound(viewModel)
            val change = store.toggleFavourite(key, post)
            assertEquals(PostChange.Applied(post.copy(isFavourited = true)), change)
            runCurrent()
            assertEquals(listOf(true), states.latestPosts().map { it.isFavourited })
        }

    @Test
    fun `leaves out a deleted post`() =
        runTest(dispatcher) {
            val store =
                PostStore(sessions = SessionProvider { session }, scope = backgroundScope, log = diagnostics.log)
            val viewModel = newViewModel(store = store)
            val states = showFound(viewModel)
            store.markDeleted(key, post.id)
            runCurrent()
            assertEquals(emptyList(), states.latestPosts())
            assertEquals(SearchUiState.Results(found.copy(posts = emptyList())), states.last())
        }

    @Test
    fun `reports a failed toggle and puts the post back`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            val states = showFound(viewModel)
            viewModel.onPostAction(post, PostAction.ToggleFavourite)
            runCurrent()
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.NotFound)), events)
            assertEquals(listOf(post.isFavourited), states.latestPosts().map { it.isFavourited })
        }

    @Test
    fun `turns navigation actions into events`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(post, PostAction.OpenThread)
            viewModel.onPostAction(post, PostAction.OpenAuthor(post.author))
            viewModel.onPostAction(post, PostAction.Reply)
            viewModel.onPostAction(post, PostAction.Quote)
            viewModel.onPostAction(post, PostAction.OpenMedia(index = 1))
            viewModel.onPostAction(post, PostAction.OpenEngagement(EngagementKind.Boosts))
            runCurrent()
            assertEquals(
                listOf(
                    PostNavigationEvent.OpenThread(post.id),
                    PostNavigationEvent.OpenProfile(post.author.id),
                    PostNavigationEvent.Reply(post.id),
                    PostNavigationEvent.Quote(post.id),
                    PostNavigationEvent.OpenMedia(post.id, 1),
                    PostNavigationEvent.OpenEngagement(post.id, EngagementKind.Boosts),
                ),
                events,
            )
        }
}

/** How long the reader must stop typing before the query is sent. */
private const val DEBOUNCE_MILLIS = 350L

/** How long a slow search takes. */
private const val SLOW_MILLIS = 1_000L
