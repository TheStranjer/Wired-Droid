package zone.thewired.droid.feature.admin.users

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.protocol.admin.AdminUserOrigin
import zone.thewired.droid.core.protocol.admin.AdminUserQuery
import zone.thewired.droid.core.protocol.admin.AdminUserRole
import zone.thewired.droid.core.protocol.admin.AdminUserStatus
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
import kotlin.test.assertTrue

/** Tests what the users view model loads. */
@OptIn(ExperimentalCoroutinesApi::class)
class UsersViewModelTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key)
    private val first = SampleData.adminUser("2")
    private val second = SampleData.adminUser("3")

    /** Points the main dispatcher at the test one and serves one account. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.admin.users.users = { _, _ -> page(listOf(first)) }
    }

    /** Puts the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A page of [users] that continues at [next]. */
    private fun page(
        users: List<AdminUser>,
        next: Cursor? = null,
    ): Outcome<Page<AdminUser>> = Outcome.Success(Page(users, next, previous = null))

    /** A view model of the test account. */
    private fun newViewModel(
        sessions: SessionProvider = SessionProvider { session },
        log: LogSink = diagnostics.log,
    ) = UsersViewModel(account = key.storageKey, sessions = sessions, log = log)

    @Test
    fun `lists every account to start with`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(AdminUserQuery(), viewModel.query.value)
            assertEquals(listOf(first), viewModel.users.asSnapshot())
            assertEquals(listOf("users |Any|Any|Any null"), session.admin.users.calls)
        }

    @Test
    fun `the search applies the typed text, trimmed`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.searchText.setTextAndPlaceCursorAtEnd(" ann ")
            viewModel.search()
            viewModel.users.asSnapshot()
            assertEquals(
                "users ann|Any|Any|Any null",
                session.admin.users.calls
                    .last(),
            )
        }

    @Test
    fun `each filter narrows the list`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.selectOrigin(AdminUserOrigin.Local)
            viewModel.selectStatus(AdminUserStatus.Pending)
            viewModel.selectRole(AdminUserRole.Moderators)
            viewModel.users.asSnapshot()
            val expected =
                AdminUserQuery(
                    origin = AdminUserOrigin.Local,
                    status = AdminUserStatus.Pending,
                    role = AdminUserRole.Moderators,
                )
            assertEquals(expected, viewModel.query.value)
            assertEquals(
                "users |Local|Pending|Moderators null",
                session.admin.users.calls
                    .last(),
            )
        }

    @Test
    fun `pages through accounts`() =
        runTest(dispatcher) {
            session.admin.users.users = { _, cursor ->
                if (cursor == null) page(listOf(first), next = Cursor("page=2")) else page(listOf(second))
            }
            assertEquals(listOf(first, second), newViewModel().users.asSnapshot())
            assertEquals(listOf("users |Any|Any|Any null", "users |Any|Any|Any page=2"), session.admin.users.calls)
        }

    @Test
    fun `a failed load shows as an error`() =
        runTest(dispatcher) {
            session.admin.users.users = { _, _ -> Outcome.Failure(SessionError.Forbidden) }
            val shown = newViewModel().users.asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT })
            assertTrue(shown.isEmpty())
        }

    @Test
    fun `without a session the account counts as signed out`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val shown = viewModel.users.asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT })
            assertTrue(shown.isEmpty())
            assertTrue(
                session.admin.users.calls
                    .isEmpty(),
            )
        }

    @Test
    fun `leaves breadcrumbs without the search text`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            viewModel.searchText.setTextAndPlaceCursorAtEnd("ann")
            viewModel.search()
            viewModel.users.asSnapshot()
            assertEquals(
                listOf(
                    "search applied",
                    "users page requested: Any/Any/Any, start",
                    "users page arrived: 1, next absent",
                ),
                lines,
            )
        }
}
