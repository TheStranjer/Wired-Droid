package zone.thewired.droid.feature.admin.users

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.core.protocol.session.Outcome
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

/** Tests what the user view model loads and changes. */
@OptIn(ExperimentalCoroutinesApi::class)
class UserViewModelTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The dispatcher that stands in for the main one. */
    private val dispatcher = StandardTestDispatcher()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** The account as the server first answers it. */
    private val detail = SampleData.adminUserDetail("2")

    /** Points the main dispatcher at the test one and serves one account. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.admin.users.user = { Outcome.Success(detail) }
    }

    /** Puts the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model of the account "2" on the test account's server. */
    private fun newViewModel(sessions: SessionProvider = SessionProvider { session }) =
        UserViewModel(account = key.storageKey, userId = "2", sessions = sessions, log = diagnostics.log)

    /** A view model that has finished its first load. */
    private fun TestScope.loadedViewModel(): UserViewModel {
        val viewModel = newViewModel()
        runCurrent()
        return viewModel
    }

    @Test
    fun `loads the account`() =
        runTest(dispatcher) {
            val viewModel = loadedViewModel()
            assertEquals(detail, viewModel.state.value.detail)
            assertFalse(viewModel.state.value.isLoading)
            assertEquals(listOf("user 2"), session.admin.users.calls)
        }

    @Test
    fun `a failed load keeps the error and a retry loads again`() =
        runTest(dispatcher) {
            session.admin.users.user = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = loadedViewModel()
            assertEquals(SessionError.NotFound, viewModel.state.value.error)
            assertNull(viewModel.state.value.detail)
            assertFalse(viewModel.state.value.isLoading)
            session.admin.users.user = { Outcome.Success(detail) }
            viewModel.reload()
            assertTrue(viewModel.state.value.isLoading)
            runCurrent()
            assertEquals(detail, viewModel.state.value.detail)
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `an action shows the account as it now is`() =
        runTest(dispatcher) {
            val inactive = detail.copy(user = detail.user.copy(isActive = false))
            session.admin.users.perform = { _, _ -> Outcome.Success(inactive) }
            val viewModel = loadedViewModel()
            viewModel.perform(AdminUserAction.Deactivate)
            assertTrue(viewModel.state.value.isBusy)
            runCurrent()
            assertEquals(inactive, viewModel.state.value.detail)
            assertFalse(viewModel.state.value.isBusy)
            assertEquals(
                "perform 2 Deactivate",
                session.admin.users.calls
                    .last(),
            )
        }

    @Test
    fun `deleting leaves the page with nothing to show`() =
        runTest(dispatcher) {
            session.admin.users.perform = { _, _ -> Outcome.Success(null) }
            val viewModel = loadedViewModel()
            viewModel.perform(AdminUserAction.Delete)
            runCurrent()
            assertTrue(viewModel.state.value.isGone)
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `a failed action keeps the account and shows the error`() =
        runTest(dispatcher) {
            session.admin.users.perform = { _, _ -> Outcome.Failure(SessionError.Forbidden) }
            val viewModel = loadedViewModel()
            viewModel.perform(AdminUserAction.Deactivate)
            runCurrent()
            assertEquals(detail, viewModel.state.value.detail)
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isBusy)
            assertFalse(viewModel.state.value.isGone)
        }

    @Test
    fun `an action while another is on its way is ignored`() =
        runTest(dispatcher) {
            session.admin.users.perform = { _, _ -> Outcome.Success(detail) }
            val viewModel = loadedViewModel()
            viewModel.perform(AdminUserAction.Deactivate)
            viewModel.perform(AdminUserAction.Deactivate)
            runCurrent()
            assertEquals(listOf("user 2", "perform 2 Deactivate"), session.admin.users.calls)
        }

    @Test
    fun `nothing is done before the account has loaded`() =
        runTest(dispatcher) {
            session.admin.users.user = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = loadedViewModel()
            viewModel.perform(AdminUserAction.Delete)
            viewModel.togglePolicy(AdminPolicy.StripMedia)
            runCurrent()
            assertEquals(listOf("user 2"), session.admin.users.calls)
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `a policy that is off is turned on`() =
        runTest(dispatcher) {
            val stripped = detail.copy(user = detail.user.copy(policies = setOf(AdminPolicy.StripMedia)))
            session.admin.users.setPolicy = { _, _, _ -> Outcome.Success(stripped) }
            val viewModel = loadedViewModel()
            viewModel.togglePolicy(AdminPolicy.StripMedia)
            runCurrent()
            assertEquals(stripped, viewModel.state.value.detail)
            assertEquals(
                "setPolicy 2 StripMedia true",
                session.admin.users.calls
                    .last(),
            )
        }

    @Test
    fun `a policy that is on is turned off`() =
        runTest(dispatcher) {
            val stripped = detail.copy(user = detail.user.copy(policies = setOf(AdminPolicy.StripMedia)))
            session.admin.users.user = { Outcome.Success(stripped) }
            session.admin.users.setPolicy = { _, _, _ -> Outcome.Success(detail) }
            val viewModel = loadedViewModel()
            viewModel.togglePolicy(AdminPolicy.StripMedia)
            runCurrent()
            assertEquals(detail, viewModel.state.value.detail)
            assertEquals(
                "setPolicy 2 StripMedia false",
                session.admin.users.calls
                    .last(),
            )
        }

    @Test
    fun `dismissing forgets the error`() =
        runTest(dispatcher) {
            session.admin.users.user = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = loadedViewModel()
            viewModel.dismissError()
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `without a session the account counts as signed out`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            runCurrent()
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            assertTrue(
                session.admin.users.calls
                    .isEmpty(),
            )
        }
}
