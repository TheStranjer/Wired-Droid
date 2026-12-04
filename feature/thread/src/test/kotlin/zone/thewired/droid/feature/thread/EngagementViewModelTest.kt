package zone.thewired.droid.feature.thread

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.ReactionAccounts
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class EngagementViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val first = SampleData.author("1")
    private val second = SampleData.author("2")
    private val third = SampleData.author("3")
    private val cursor = Cursor("older")

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(
        kind: EngagementKind = EngagementKind.Favourites,
        sessions: SessionProvider = SessionProvider { session },
        account: String = key.storageKey,
        log: LogSink = diagnostics.log,
    ) = EngagementViewModel(account = account, postId = "7", kind = kind, sessions = sessions, log = log)

    private fun page(
        vararg authors: Author,
        next: Cursor? = null,
    ): Outcome<Page<Author>> = Outcome.Success(Page(items = authors.toList(), next = next, previous = null))

    private fun loaded(
        vararg authors: Author,
        hasMore: Boolean = false,
        isLoadingMore: Boolean = false,
        moreError: SessionError? = null,
    ) = EngagementUiState.Loaded(
        groups = listOf(EngagementGroup(reaction = null, accounts = authors.toList())),
        hasMore = hasMore,
        isLoadingMore = isLoadingMore,
        moreError = moreError,
    )

    /** Answers the favourites with [first] and [second], then [older] for the page after them. */
    private fun twoPages(older: suspend () -> Outcome<Page<Author>>) {
        session.interactions.favouritedBy = { _, from ->
            if (from == null) page(first, second, next = cursor) else older()
        }
    }

    @Test
    fun `loads who favourited the post`() =
        runTest(dispatcher) {
            session.interactions.favouritedBy = { _, _ -> page(first, second) }
            val viewModel = newViewModel()
            assertEquals(EngagementUiState.Loading, viewModel.state.value)
            runCurrent()
            assertEquals(loaded(first, second), viewModel.state.value)
            assertEquals(listOf("favouritedBy 7 null"), session.interactions.calls)
        }

    @Test
    fun `loads who boosted the post`() =
        runTest(dispatcher) {
            session.interactions.boostedBy = { _, _ -> page(first, next = cursor) }
            val viewModel = newViewModel(kind = EngagementKind.Boosts)
            runCurrent()
            assertEquals(loaded(first, hasMore = true), viewModel.state.value)
            assertEquals(listOf("boostedBy 7 null"), session.interactions.calls)
        }

    @Test
    fun `loads who quoted the post`() =
        runTest(dispatcher) {
            session.interactions.quotedBy = { _, _ -> page(third) }
            val viewModel = newViewModel(kind = EngagementKind.Quotes)
            runCurrent()
            assertEquals(loaded(third), viewModel.state.value)
            assertEquals(listOf("quotedBy 7 null"), session.interactions.calls)
        }

    @Test
    fun `groups the reactions by emoji`() =
        runTest(dispatcher) {
            val fire = Reaction(emoji = "🔥", url = null, count = 2, isMine = true)
            val cat = Reaction(emoji = "blobcat", url = "https://example.com/blobcat.png", count = 1, isMine = false)
            session.interactions.reactionAccounts = {
                Outcome.Success(
                    listOf(
                        ReactionAccounts(reaction = fire, accounts = listOf(first, second)),
                        ReactionAccounts(reaction = cat, accounts = listOf(third)),
                    ),
                )
            }
            val viewModel = newViewModel(kind = EngagementKind.Reactions)
            runCurrent()
            val groups =
                listOf(
                    EngagementGroup(reaction = fire, accounts = listOf(first, second)),
                    EngagementGroup(reaction = cat, accounts = listOf(third)),
                )
            assertEquals(EngagementUiState.Loaded(groups = groups, hasMore = false), viewModel.state.value)
            viewModel.loadMore()
            runCurrent()
            assertEquals(listOf("reactionAccounts 7"), session.interactions.calls)
        }

    @Test
    fun `fails with the error the server answered`() =
        runTest(dispatcher) {
            session.interactions.favouritedBy = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(EngagementUiState.Failed(SessionError.NotFound), viewModel.state.value)
        }

    @Test
    fun `fails when the reactions cannot be read`() =
        runTest(dispatcher) {
            session.interactions.reactionAccounts = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel(kind = EngagementKind.Reactions)
            runCurrent()
            assertEquals(EngagementUiState.Failed(SessionError.NotFound), viewModel.state.value)
        }

    @Test
    fun `fails as unauthorized when the account is unknown`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            runCurrent()
            assertEquals(EngagementUiState.Failed(SessionError.Unauthorized), viewModel.state.value)
            assertEquals(emptyList(), session.interactions.calls)
        }

    @Test
    fun `fails as unauthorized when the account key is malformed`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(account = "garbage")
            runCurrent()
            assertEquals(EngagementUiState.Failed(SessionError.Unauthorized), viewModel.state.value)
        }

    @Test
    fun `loads again after a failure when asked to retry`() =
        runTest(dispatcher) {
            session.interactions.favouritedBy = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            runCurrent()
            session.interactions.favouritedBy = { _, _ -> page(first) }
            viewModel.retry()
            assertEquals(EngagementUiState.Loading, viewModel.state.value)
            runCurrent()
            assertEquals(loaded(first), viewModel.state.value)
            assertEquals(listOf("favouritedBy 7 null", "favouritedBy 7 null"), session.interactions.calls)
        }

    @Test
    fun `ignores a retry or a request for more while loading`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Outcome<Page<Author>>>()
            session.interactions.favouritedBy = { _, _ -> gate.await() }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.retry()
            viewModel.loadMore()
            runCurrent()
            assertEquals(listOf("favouritedBy 7 null"), session.interactions.calls)
            gate.complete(page(first))
            runCurrent()
            assertEquals(loaded(first), viewModel.state.value)
        }

    @Test
    fun `appends the next page once and drops duplicates`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Outcome<Page<Author>>>()
            twoPages { gate.await() }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.loadMore()
            viewModel.loadMore()
            runCurrent()
            assertEquals(loaded(first, second, hasMore = true, isLoadingMore = true), viewModel.state.value)
            gate.complete(page(second, third))
            runCurrent()
            assertEquals(loaded(first, second, third), viewModel.state.value)
            assertEquals(listOf("favouritedBy 7 null", "favouritedBy 7 older"), session.interactions.calls)
        }

    @Test
    fun `asks for nothing when there is no more`() =
        runTest(dispatcher) {
            session.interactions.favouritedBy = { _, _ -> page(first) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.loadMore()
            runCurrent()
            assertEquals(loaded(first), viewModel.state.value)
            assertEquals(listOf("favouritedBy 7 null"), session.interactions.calls)
        }

    @Test
    fun `keeps the list when a page fails and clears the error on the next try`() =
        runTest(dispatcher) {
            twoPages { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.loadMore()
            runCurrent()
            assertEquals(
                loaded(first, second, hasMore = true, moreError = SessionError.NotFound),
                viewModel.state.value,
            )
            twoPages { page(third) }
            viewModel.loadMore()
            assertEquals(loaded(first, second, hasMore = true, isLoadingMore = true), viewModel.state.value)
            runCurrent()
            assertEquals(loaded(first, second, third), viewModel.state.value)
        }

    @Test
    fun `leaves breadcrumbs for loads and pages`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            twoPages { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel(log = { _, _, message -> lines += message })
            runCurrent()
            viewModel.loadMore()
            runCurrent()
            session.interactions.favouritedBy = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            viewModel.retry()
            runCurrent()
            assertEquals(
                listOf(
                    "load requested (favourites)",
                    "page arrived: 2 accounts, next cursor present",
                    "more requested",
                    "more failed: NotFound",
                    "load requested (favourites)",
                    "load failed: NotFound",
                ),
                lines,
            )
        }

    @Test
    fun `leaves breadcrumbs for reactions and a missing session`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val sink = LogSink { _, _, message -> lines += message }
            session.interactions.reactionAccounts = { Outcome.Success(emptyList()) }
            val reactions = newViewModel(kind = EngagementKind.Reactions, log = sink)
            runCurrent()
            val signedOut = newViewModel(sessions = SessionProvider { null }, log = sink)
            runCurrent()
            assertEquals(EngagementUiState.Loaded(groups = emptyList(), hasMore = false), reactions.state.value)
            assertEquals(EngagementUiState.Failed(SessionError.Unauthorized), signedOut.state.value)
            assertEquals(
                listOf(
                    "load requested (reactions)",
                    "reactions arrived: 0 emoji",
                    "load requested (favourites)",
                    "no session for the account",
                    "load failed: Unauthorized",
                ),
                lines,
            )
        }

    @Test
    fun `refreshing keeps the accounts and then shows the new copy`() =
        runTest(dispatcher) {
            session.interactions.favouritedBy = { _, _ -> page(first, next = cursor) }
            val viewModel = newViewModel()
            runCurrent()
            val gate = CompletableDeferred<Outcome<Page<Author>>>()
            session.interactions.favouritedBy = { _, _ -> gate.await() }
            viewModel.refresh()
            runCurrent()
            viewModel.refresh()
            viewModel.loadMore()
            runCurrent()
            assertEquals(loaded(first, hasMore = true).copy(isRefreshing = true), viewModel.state.value)
            assertEquals(listOf("favouritedBy 7 null", "favouritedBy 7 null"), session.interactions.calls)
            gate.complete(page(second, third))
            runCurrent()
            assertEquals(loaded(second, third), viewModel.state.value)
        }

    @Test
    fun `a failed refresh keeps the accounts and says why`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            twoPages { page(third) }
            val viewModel = newViewModel(log = { _, _, message -> lines += message })
            runCurrent()
            val error = SessionError.Network(detail = "down")
            session.interactions.favouritedBy = { _, _ -> Outcome.Failure(error) }
            viewModel.refresh()
            runCurrent()
            assertEquals(
                loaded(first, second, hasMore = true).copy(refreshError = error),
                viewModel.state.value,
            )
            assertEquals(
                listOf("refresh requested (favourites)", "refresh failed: $error"),
                lines.takeLast(2),
            )
            twoPages { page(third) }
            viewModel.loadMore()
            runCurrent()
            assertEquals("favouritedBy 7 older", session.interactions.calls.last())
        }

    @Test
    fun `refreshing a failed list loads it again`() =
        runTest(dispatcher) {
            session.interactions.favouritedBy = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            runCurrent()
            session.interactions.favouritedBy = { _, _ -> page(first) }
            viewModel.refresh()
            assertEquals(EngagementUiState.Loading, viewModel.state.value)
            runCurrent()
            assertEquals(loaded(first), viewModel.state.value)
        }

    @Test
    fun `refreshing while loading does nothing`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Outcome<Page<Author>>>()
            session.interactions.favouritedBy = { _, _ -> gate.await() }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.refresh()
            runCurrent()
            assertEquals(listOf("favouritedBy 7 null"), session.interactions.calls)
            gate.complete(page(first))
            runCurrent()
            assertEquals(loaded(first), viewModel.state.value)
        }

    @Test
    fun `refreshing while the next page is on its way does nothing`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Outcome<Page<Author>>>()
            twoPages { gate.await() }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.loadMore()
            runCurrent()
            viewModel.refresh()
            runCurrent()
            assertEquals(loaded(first, second, hasMore = true, isLoadingMore = true), viewModel.state.value)
            assertEquals(listOf("favouritedBy 7 null", "favouritedBy 7 older"), session.interactions.calls)
        }

    @Test
    fun `refreshing reactions reloads every group`() =
        runTest(dispatcher) {
            val fire = Reaction(emoji = "🔥", url = null, count = 1, isMine = false)
            val cat = Reaction(emoji = "🐱", url = null, count = 1, isMine = false)
            session.interactions.reactionAccounts = {
                Outcome.Success(listOf(ReactionAccounts(reaction = fire, accounts = listOf(first))))
            }
            val viewModel = newViewModel(kind = EngagementKind.Reactions)
            runCurrent()
            session.interactions.reactionAccounts = {
                Outcome.Success(
                    listOf(
                        ReactionAccounts(reaction = fire, accounts = listOf(second)),
                        ReactionAccounts(reaction = cat, accounts = listOf(third)),
                    ),
                )
            }
            viewModel.refresh()
            runCurrent()
            val groups =
                listOf(
                    EngagementGroup(reaction = fire, accounts = listOf(second)),
                    EngagementGroup(reaction = cat, accounts = listOf(third)),
                )
            assertEquals(EngagementUiState.Loaded(groups = groups, hasMore = false), viewModel.state.value)
            assertEquals(listOf("reactionAccounts 7", "reactionAccounts 7"), session.interactions.calls)
        }
}
