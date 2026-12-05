package zone.thewired.droid.feature.notifications

import androidx.paging.LoadState
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.asSnapshot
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
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostNavigationEvent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class FollowRequestsViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val author = SampleData.author("9")
    private val other = SampleData.author("10")
    private val lines = mutableListOf<String>()
    private val log =
        LogSink { level, tag, message ->
            lines += message
            diagnostics.log.log(level, tag, message)
        }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(
        account: String = key.storageKey,
        sessions: SessionProvider = SessionProvider { session },
    ) = FollowRequestsViewModel(account = account, sessions = sessions, log = log)

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: FollowRequestsViewModel): List<PostNavigationEvent> {
        val events = mutableListOf<PostNavigationEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** Loads the list of [viewModel], which must fail, and gives the error it failed with. */
    private suspend fun failureOf(viewModel: FollowRequestsViewModel): SessionError {
        val states = mutableListOf<LoadState>()
        val shown: List<Author> =
            viewModel.requests.asSnapshot(
                onError = { loadStates ->
                    states += loadStates.refresh
                    ErrorRecovery.RETURN_CURRENT_SNAPSHOT
                },
            )
        assertTrue(shown.isEmpty())
        val failed = assertIs<LoadState.Error>(states.first())
        return assertIs<SessionErrorException>(failed.error).error
    }

    @Test
    fun `lists the accounts that wait`() =
        runTest(dispatcher) {
            session.notifications.followRequests = {
                Outcome.Success(Page(listOf(author, other), next = null, previous = null))
            }
            assertEquals(listOf(author, other), newViewModel().requests.asSnapshot())
            assertEquals(listOf("followRequests null"), session.notifications.calls)
            assertTrue("page arrived: 2 requests" in lines)
        }

    @Test
    fun `a failed page is reported`() =
        runTest(dispatcher) {
            session.notifications.followRequests = { Outcome.Failure(SessionError.NotFound) }
            assertEquals(SessionError.NotFound, failureOf(newViewModel()))
            assertTrue("page failed: NotFound" in lines)
        }

    @Test
    fun `without a session nothing is asked`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            assertEquals(SessionError.Unauthorized, failureOf(viewModel))
            assertTrue("no session for the account" in lines)
            assertEquals(emptyList(), session.notifications.calls)
        }

    @Test
    fun `accepting tells the server`() =
        runTest(dispatcher) {
            session.notifications.authorizeFollowRequest = { Outcome.Success(Unit) }
            val viewModel = newViewModel()
            viewModel.answer(author, FollowAnswer.Accepted)
            runCurrent()
            assertEquals(listOf("authorizeFollowRequest 9"), session.notifications.calls)
            assertEquals(mapOf("9" to FollowAnswer.Accepted), viewModel.answers.value)
        }

    @Test
    fun `a tap on an account opens its profile`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onOpenAccount(author)
            runCurrent()
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.OpenProfile(accountId = "9")), events)
        }

    @Test
    fun `a key that does not parse has no session`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(account = "nonsense")
            assertEquals(SessionError.Unauthorized, failureOf(viewModel))
            assertEquals(emptyList(), session.notifications.calls)
        }
}
