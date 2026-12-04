package zone.thewired.droid.feature.lists

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Author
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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ListMembersViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key)
    private val member = SampleData.author("42")
    private val other = SampleData.author("43")

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.lists.members = { _, _ -> page(listOf(member, other)) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun page(
        authors: List<Author>,
        next: Cursor? = null,
    ): Outcome<Page<Author>> = Outcome.Success(Page(authors, next, previous = null))

    private fun newViewModel(
        sessions: SessionProvider = SessionProvider { session },
        log: LogSink = diagnostics.log,
    ) = ListMembersViewModel(account = key.storageKey, listId = "7", sessions = sessions, log = log)

    /** Types [text] into the search field and searches for it. */
    private fun TestScope.searchFor(
        viewModel: ListMembersViewModel,
        text: String,
    ) {
        viewModel.query.setTextAndPlaceCursorAtEnd(text)
        viewModel.search()
        runCurrent()
    }

    /** Collects the requests to load the members again; the list grows as they arrive. */
    private fun TestScope.collectRefreshes(viewModel: ListMembersViewModel): List<Unit> {
        val requests = mutableListOf<Unit>()
        backgroundScope.launch { viewModel.refreshRequests.collect { requests += it } }
        runCurrent()
        return requests
    }

    @Test
    fun `pages the members`() =
        runTest(dispatcher) {
            session.lists.members = { _, cursor ->
                if (cursor == null) page(listOf(member), next = Cursor("c1")) else page(listOf(other))
            }
            assertEquals(listOf(member, other), newViewModel().members.asSnapshot())
            assertEquals(listOf("members 7 null", "members 7 c1"), session.lists.calls)
        }

    @Test
    fun `a missing session fails the members`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val shown = viewModel.members.asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT })
            assertTrue(shown.isEmpty())
            assertTrue(session.lists.calls.isEmpty())
        }

    @Test
    fun `searches the followed accounts`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<List<Author>>>()
            session.lists.followedAccounts = { answer.await() }
            val viewModel = newViewModel()
            searchFor(viewModel, " ada ")
            assertTrue(viewModel.state.value.isSearching)
            answer.complete(Outcome.Success(listOf(member)))
            runCurrent()
            assertEquals(ListMembersUiState(suggestions = listOf(member)), viewModel.state.value)
            assertEquals(listOf("followed ada"), session.lists.calls)
        }

    @Test
    fun `a newer search replaces one still on its way`() =
        runTest(dispatcher) {
            val slow = CompletableDeferred<Outcome<List<Author>>>()
            session.lists.followedAccounts = { text ->
                if (text == "a") slow.await() else Outcome.Success(listOf(other))
            }
            val viewModel = newViewModel()
            searchFor(viewModel, "a")
            searchFor(viewModel, "ada")
            slow.complete(Outcome.Success(listOf(member)))
            runCurrent()
            assertEquals(listOf(other), viewModel.state.value.suggestions)
            assertFalse(viewModel.state.value.isSearching)
        }

    @Test
    fun `a blank query clears the suggestions without a call`() =
        runTest(dispatcher) {
            session.lists.followedAccounts = { Outcome.Success(listOf(member)) }
            val viewModel = newViewModel()
            searchFor(viewModel, "ada")
            searchFor(viewModel, "  ")
            assertTrue(
                viewModel.state.value.suggestions
                    .isEmpty(),
            )
            assertEquals(listOf("followed ada"), session.lists.calls)
        }

    @Test
    fun `shows a search failure`() =
        runTest(dispatcher) {
            session.lists.followedAccounts = { Outcome.Failure(SessionError.Forbidden) }
            val viewModel = newViewModel()
            searchFor(viewModel, "ada")
            assertEquals(ListMembersUiState(error = SessionError.Forbidden), viewModel.state.value)
        }

    @Test
    fun `adds a suggested account`() =
        runTest(dispatcher) {
            session.lists.followedAccounts = { Outcome.Success(listOf(member, other)) }
            val answer = CompletableDeferred<Outcome<Unit>>()
            session.lists.addMember = { _, _ -> answer.await() }
            val viewModel = newViewModel()
            val refreshes = collectRefreshes(viewModel)
            searchFor(viewModel, "ada")
            viewModel.add(member)
            runCurrent()
            assertEquals(setOf("42"), viewModel.state.value.pendingIds)
            answer.complete(Outcome.Success(Unit))
            runCurrent()
            assertEquals("add 7 42", session.lists.calls.last())
            assertEquals(listOf(other), viewModel.state.value.suggestions)
            assertEquals(1, refreshes.size)
            assertTrue(
                viewModel.state.value.pendingIds
                    .isEmpty(),
            )
        }

    @Test
    fun `shows an add failure`() =
        runTest(dispatcher) {
            session.lists.addMember = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val refreshes = collectRefreshes(viewModel)
            viewModel.add(member)
            runCurrent()
            assertEquals(ListMembersUiState(error = SessionError.NotFound), viewModel.state.value)
            assertTrue(refreshes.isEmpty())
        }

    @Test
    fun `removes a member at once`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<Unit>>()
            session.lists.removeMember = { _, _ -> answer.await() }
            val viewModel = newViewModel()
            viewModel.remove("42")
            runCurrent()
            assertEquals(setOf("42"), viewModel.state.value.pendingIds)
            assertEquals(listOf(other), viewModel.members.asSnapshot())
            answer.complete(Outcome.Success(Unit))
            runCurrent()
            assertTrue(
                viewModel.state.value.pendingIds
                    .isEmpty(),
            )
            assertEquals(listOf(other), viewModel.members.asSnapshot())
            assertTrue("remove 7 42" in session.lists.calls)
        }

    @Test
    fun `puts a member back when removing fails`() =
        runTest(dispatcher) {
            session.lists.removeMember = { _, _ -> Outcome.Failure(SessionError.Forbidden) }
            val viewModel = newViewModel()
            viewModel.remove("42")
            runCurrent()
            assertEquals(listOf(member, other), viewModel.members.asSnapshot())
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
            assertTrue(
                viewModel.state.value.pendingIds
                    .isEmpty(),
            )
        }

    @Test
    fun `dismisses the error`() =
        runTest(dispatcher) {
            session.lists.addMember = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            viewModel.add(member)
            runCurrent()
            viewModel.dismissError()
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `leaves breadcrumbs without the query`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            session.lists.followedAccounts = { Outcome.Success(listOf(member)) }
            session.lists.addMember = { _, _ -> Outcome.Success(Unit) }
            session.lists.removeMember = { _, _ -> Outcome.Success(Unit) }
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            searchFor(viewModel, "secret")
            viewModel.add(member)
            runCurrent()
            viewModel.remove("43")
            runCurrent()
            viewModel.members.asSnapshot()
            assertEquals(
                listOf(
                    "search requested",
                    "suggestions arrived: 1",
                    "add requested: 42",
                    "added: 42",
                    "remove requested: 43",
                    "removed: 43",
                    "members page requested: start",
                ),
                lines,
            )
        }
}
