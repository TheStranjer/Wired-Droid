package zone.thewired.droid.feature.search

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.protocol.session.SearchType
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

/** Loading the pages after the first answer. */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelMoreTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val states = mutableListOf<SearchUiState>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.search.search = { Outcome.Success(found(posts = ids("p", 0..19), accounts = listOf("1"))) }
        session.search.searchPage = { _, _, _ -> Outcome.Success(found(posts = ids("q", 1..5))) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** The ids made of [prefix] and each number of [numbers]. */
    private fun ids(
        prefix: String,
        numbers: IntRange,
    ): List<String> = numbers.map { "$prefix$it" }

    /** Results with a post, account or hashtag for each given id. */
    private fun found(
        posts: List<String> = emptyList(),
        accounts: List<String> = emptyList(),
        hashtags: List<String> = emptyList(),
    ): SearchResults =
        SearchResults(
            accounts = accounts.map { SearchFixtures.account(id = it) },
            posts = posts.map { SearchFixtures.post().copy(id = it) },
            hashtags = hashtags,
        )

    /** A view model whose state is collected as a screen would, after it searched for `cats`. */
    private fun TestScope.searched(): SearchViewModel {
        val sessions = SessionProvider { session }
        val store = PostStore(sessions = sessions, scope = backgroundScope, log = diagnostics.log)
        val viewModel =
            SearchViewModel(account = key.storageKey, sessions = sessions, store = store, log = diagnostics.log)
        backgroundScope.launch { viewModel.state.collect { states += it } }
        runCurrent()
        type(viewModel, "cats")
        return viewModel
    }

    /** Types [text] into the field and lets the pause after which it is sent pass. */
    private fun TestScope.type(
        viewModel: SearchViewModel,
        text: String,
    ) {
        viewModel.query.setTextAndPlaceCursorAtEnd(text)
        Snapshot.sendApplyNotifications()
        runCurrent()
        advanceTimeBy(PAST_PAUSE_MILLIS)
        runCurrent()
    }

    /** Asks for the next page of [type] and lets what is due run. */
    private fun TestScope.loadMore(
        viewModel: SearchViewModel,
        type: SearchType,
    ) {
        viewModel.loadMore(type)
        runCurrent()
    }

    /** The latest state, which holds results. */
    private fun latest(): SearchUiState.Results = assertIs<SearchUiState.Results>(states.last())

    /** The ids of the posts shown now. */
    private fun postIds(): List<String> = latest().results.posts.map { it.id }

    /** The next-page requests sent so far. */
    private fun pageCalls(): List<String> = session.search.calls.filter { it.startsWith("searchPage") }

    @Test
    fun `a full kind offers more`() =
        runTest(dispatcher) {
            val viewModel = searched()
            val shown = assertIs<SearchUiState.Results>(viewModel.state.value)
            assertEquals(setOf(SearchType.Posts), shown.moreTypes)
        }

    @Test
    fun `loading more appends the next page`() =
        runTest(dispatcher) {
            val viewModel = searched()
            loadMore(viewModel, SearchType.Posts)
            assertEquals(listOf("searchPage cats posts 20"), pageCalls())
            assertEquals(ids("p", 0..19) + ids("q", 1..5), postIds())
            assertEquals(emptySet(), latest().moreTypes)
        }

    @Test
    fun `a full next page keeps offering more`() =
        runTest(dispatcher) {
            session.search.searchPage = { _, _, offset ->
                Outcome.Success(found(posts = ids("q$offset-", 1..20)))
            }
            val viewModel = searched()
            loadMore(viewModel, SearchType.Posts)
            assertEquals(setOf(SearchType.Posts), latest().moreTypes)
            loadMore(viewModel, SearchType.Posts)
            assertEquals(listOf("searchPage cats posts 20", "searchPage cats posts 40"), pageCalls())
        }

    @Test
    fun `a repeated post is not shown twice`() =
        runTest(dispatcher) {
            session.search.searchPage = { _, _, _ -> Outcome.Success(found(posts = listOf("p1", "q1"))) }
            val viewModel = searched()
            loadMore(viewModel, SearchType.Posts)
            assertEquals(ids("p", 0..19) + "q1", postIds())
        }

    @Test
    fun `a failed page keeps what was shown and says why`() =
        runTest(dispatcher) {
            session.search.searchPage = { _, _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = searched()
            loadMore(viewModel, SearchType.Posts)
            assertEquals(SessionError.NotFound, latest().moreError)
            assertNull(latest().loadingType)
            assertEquals(ids("p", 0..19), postIds())
            loadMore(viewModel, SearchType.Posts)
            assertEquals(listOf("searchPage cats posts 20", "searchPage cats posts 20"), pageCalls())
        }

    @Test
    fun `the loading kind shows while its page is on its way`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<SearchResults>>()
            session.search.searchPage = { _, _, _ -> answer.await() }
            val viewModel = searched()
            loadMore(viewModel, SearchType.Posts)
            assertEquals(SearchType.Posts, latest().loadingType)
            loadMore(viewModel, SearchType.Posts)
            assertEquals(listOf("searchPage cats posts 20"), pageCalls())
        }

    @Test
    fun `more is ignored for a kind that has no more`() =
        runTest(dispatcher) {
            val viewModel = searched()
            loadMore(viewModel, SearchType.Accounts)
            assertEquals(emptyList(), pageCalls())
        }

    @Test
    fun `more is ignored without results`() =
        runTest(dispatcher) {
            session.search.search = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = searched()
            loadMore(viewModel, SearchType.Posts)
            assertEquals(emptyList(), pageCalls())
        }

    @Test
    fun `a new query drops the loaded pages`() =
        runTest(dispatcher) {
            val viewModel = searched()
            loadMore(viewModel, SearchType.Posts)
            session.search.search = { Outcome.Success(found(posts = listOf("d1"))) }
            type(viewModel, "dogs")
            assertEquals(listOf("d1"), postIds())
        }

    @Test
    fun `a page still on its way is dropped with its query`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<SearchResults>>()
            session.search.searchPage = { _, _, _ -> answer.await() }
            val viewModel = searched()
            loadMore(viewModel, SearchType.Posts)
            session.search.search = { Outcome.Success(found(posts = listOf("d1"))) }
            type(viewModel, "dogs")
            answer.complete(Outcome.Success(found(posts = listOf("q1"))))
            runCurrent()
            assertEquals(listOf("d1"), postIds())
            assertNull(latest().loadingType)
        }

    @Test
    fun `more hashtags and accounts append too`() =
        runTest(dispatcher) {
            session.search.search = {
                Outcome.Success(found(accounts = ids("a", 1..20), hashtags = ids("h", 1..20)))
            }
            session.search.searchPage = { _, type, _ ->
                val isAccounts = type == SearchType.Accounts
                Outcome.Success(
                    if (isAccounts) found(accounts = ids("b", 1..2)) else found(hashtags = listOf("more")),
                )
            }
            val viewModel = searched()
            loadMore(viewModel, SearchType.Accounts)
            loadMore(viewModel, SearchType.Hashtags)
            assertEquals(22, latest().results.accounts.size)
            assertEquals(21, latest().results.hashtags.size)
        }
}

/** Just longer than the pause after which the query is sent by itself. */
private const val PAST_PAUSE_MILLIS = 351L
