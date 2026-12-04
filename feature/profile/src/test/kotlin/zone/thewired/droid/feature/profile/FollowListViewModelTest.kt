package zone.thewired.droid.feature.profile

import androidx.paging.LoadState
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.LoadErrorHandler
import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.SessionErrorException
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
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class FollowListViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val second = SampleData.author("2")
    private val third = SampleData.author("3")

    /** The breadcrumbs so far; they also go to the failure report. */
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

    private fun page(
        vararg authors: Author,
        next: Cursor? = null,
    ): Outcome<Page<Author>> = Outcome.Success(Page(authors.toList(), next, null))

    private fun newViewModel(
        kind: FollowListKind = FollowListKind.Followers,
        sessions: SessionProvider = SessionProvider { session },
    ) = FollowListViewModel(account = key.storageKey, accountId = "7", kind = kind, sessions = sessions, log = log)

    /** The error the first load of [viewModel]'s accounts ended with. */
    private suspend fun loadError(viewModel: FollowListViewModel): Throwable? {
        var failure: Throwable? = null
        val handler =
            LoadErrorHandler { combinedLoadStates ->
                failure = (combinedLoadStates.refresh as? LoadState.Error)?.error
                ErrorRecovery.RETURN_CURRENT_SNAPSHOT
            }
        viewModel.accounts.asSnapshot(handler)
        return failure
    }

    @Test
    fun `lists the followers`() =
        runTest(dispatcher) {
            session.profiles.followers = { _, _ -> page(second, third) }
            assertEquals(listOf(second, third), newViewModel().accounts.asSnapshot())
            assertEquals(listOf("followers 7 null"), session.profiles.calls)
            assertTrue("page requested (followers, first)" in lines)
            assertTrue("page arrived: 2 items, next cursor absent" in lines)
        }

    @Test
    fun `lists the follows for the following kind`() =
        runTest(dispatcher) {
            session.profiles.following = { _, _ -> page(third) }
            val viewModel = newViewModel(kind = FollowListKind.Following)
            assertEquals(listOf(third), viewModel.accounts.asSnapshot())
            assertEquals(listOf("following 7 null"), session.profiles.calls)
        }

    @Test
    fun `asks the next page with its cursor`() =
        runTest(dispatcher) {
            session.profiles.followers = { _, cursor ->
                if (cursor == null) page(second, next = Cursor("max_id=9")) else page(third)
            }
            val shown = newViewModel().accounts.asSnapshot { appendScrollWhile { true } }
            assertEquals(listOf(second, third), shown)
            assertEquals(listOf("followers 7 null", "followers 7 max_id=9"), session.profiles.calls)
            assertTrue("page requested (followers, next)" in lines)
        }

    @Test
    fun `fails as signed out without a session`() =
        runTest(dispatcher) {
            val failure = loadError(newViewModel(sessions = SessionProvider { null }))
            assertEquals(SessionError.Unauthorized, assertIs<SessionErrorException>(failure).error)
            assertTrue("no session for the account" in lines)
            assertEquals(emptyList(), session.profiles.calls)
        }

    @Test
    fun `logs a failed page`() =
        runTest(dispatcher) {
            session.profiles.followers = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val failure = loadError(newViewModel())
            assertEquals(SessionError.NotFound, assertIs<SessionErrorException>(failure).error)
            assertTrue("page failed: NotFound" in lines)
        }
}
