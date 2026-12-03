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
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.richtext.RichLink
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

    private fun newViewModel(
        sessions: SessionProvider = SessionProvider { session },
        account: String = key.storageKey,
        log: LogSink = diagnostics.log,
    ) = SearchViewModel(account = account, sessions = sessions, log = log)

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
    private fun TestScope.collectEvents(viewModel: SearchViewModel): List<SearchEvent> {
        val events = mutableListOf<SearchEvent>()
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
    fun `boosts and bookmarks through the interactions`() =
        runTest(dispatcher) {
            session.interactions.setBoost = { _, boost -> Outcome.Success(post.copy(isBoosted = boost)) }
            session.interactions.setBookmark = { _, bookmark -> Outcome.Success(post.copy(isBookmarked = bookmark)) }
            val viewModel = newViewModel()
            observe(viewModel)
            typeAndSettle(viewModel, "cats")
            viewModel.onPostAction(post, PostAction.ToggleBoost)
            runCurrent()
            viewModel.onPostAction(post, PostAction.ToggleBookmark)
            runCurrent()
            assertEquals(listOf("setBoost ${post.id} true", "setBookmark ${post.id} true"), session.interactions.calls)
        }

    @Test
    fun `reacts to a post through the interactions`() =
        runTest(dispatcher) {
            session.interactions.setReaction = { _, _, _ -> Outcome.Success(post) }
            val viewModel = newViewModel()
            val states = showFound(viewModel)
            viewModel.onPostAction(post, PostAction.ToggleReaction("👍", null))
            runCurrent()
            assertEquals(listOf("setReaction ${post.id} 👍 true"), session.interactions.calls)
            assertEquals(listOf(post.id), states.latestPosts().map { it.id })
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
            assertEquals(listOf<SearchEvent>(SearchEvent.ShowError(SessionError.NotFound)), events)
            assertEquals(listOf(post.isFavourited), states.latestPosts().map { it.isFavourited })
        }

    @Test
    fun `reports a toggle without a session as unauthorized`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val events = collectEvents(viewModel)
            viewModel.onPostAction(post, PostAction.ToggleBoost)
            runCurrent()
            assertEquals(listOf<SearchEvent>(SearchEvent.ShowError(SessionError.Unauthorized)), events)
        }

    @Test
    fun `replaces the poll after a vote`() =
        runTest(dispatcher) {
            val voted = checkNotNull(post.poll).copy(hasVoted = true, ownVotes = listOf(1), votesCount = 4)
            session.publishing.vote = { _, _ -> Outcome.Success(voted) }
            val viewModel = newViewModel()
            val states = showFound(viewModel)
            viewModel.onPostAction(post, PostAction.Vote(choices = listOf(1)))
            runCurrent()
            assertEquals(listOf(voted), states.latestPosts().map { it.poll })
            assertEquals(listOf("vote poll-1 [1]"), session.publishing.calls)
        }

    @Test
    fun `reports a failed vote and keeps the poll`() =
        runTest(dispatcher) {
            session.publishing.vote = { _, _ -> Outcome.Failure(SessionError.RateLimited(retryAfterSeconds = 5L)) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            val states = showFound(viewModel)
            viewModel.onPostAction(post, PostAction.Vote(choices = listOf(0)))
            runCurrent()
            assertEquals(listOf<SearchEvent>(SearchEvent.ShowError(SessionError.RateLimited(5L))), events)
            assertEquals(listOf(post.poll), states.latestPosts().map { it.poll })
        }

    @Test
    fun `reports a vote without a session as unauthorized`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val events = collectEvents(viewModel)
            viewModel.onPostAction(post, PostAction.Vote(choices = listOf(0)))
            runCurrent()
            assertEquals(listOf<SearchEvent>(SearchEvent.ShowError(SessionError.Unauthorized)), events)
        }

    @Test
    fun `ignores a vote on a post without a poll`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(post.copy(poll = null), PostAction.Vote(choices = listOf(0)))
            runCurrent()
            assertEquals(emptyList(), events)
            assertEquals(emptyList(), session.publishing.calls)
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
                    SearchEvent.OpenThread(post.id),
                    SearchEvent.OpenProfile(post.author.id),
                    SearchEvent.Reply(post.id),
                    SearchEvent.Quote(post.id),
                    SearchEvent.OpenMedia(post.id, 1),
                    SearchEvent.OpenEngagement(post.id, EngagementKind.Boosts),
                ),
                events,
            )
        }

    @Test
    fun `turns links into events`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            val tag = RichLink.Hashtag(name = "wired", url = "https://x/tags/wired")
            viewModel.onPostAction(post, PostAction.OpenLink(tag))
            viewModel.onPostAction(post, PostAction.OpenLink(RichLink.Url(url = "https://example.com/a")))
            val mention = RichLink.Mention(url = "https://x/@lain", text = "@lain")
            viewModel.onPostAction(post, PostAction.OpenLink(mention))
            runCurrent()
            assertEquals(
                listOf(
                    SearchEvent.OpenHashtag("wired"),
                    SearchEvent.OpenUrl("https://example.com/a"),
                    SearchEvent.OpenUrl("https://x/@lain"),
                ),
                events,
            )
        }
}

/** How long the reader must stop typing before the query is sent. */
private const val DEBOUNCE_MILLIS = 350L

/** How long a slow search takes. */
private const val SLOW_MILLIS = 1_000L
