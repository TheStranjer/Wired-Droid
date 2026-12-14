package zone.thewired.droid.feature.admin

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.signin.AdminAccess
import zone.thewired.droid.core.protocol.signin.SignInAccess
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.feature.admin.AdminAccessTestDoubles.FakeAccounts
import zone.thewired.droid.feature.admin.AdminAccessTestDoubles.ScriptedFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Checks when the admin sign-in is offered and how starting it goes. */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminAccessViewModelTest {
    /** Says what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** Runs the view model's work at once. */
    private val dispatcher = UnconfinedTestDispatcher()

    private val accounts = FakeAccounts(AdminAccessTestDoubles.account())
    private val flow = ScriptedFlow()

    /** The addresses the view model asked to open. */
    private val urls = mutableListOf<String>()

    /** Makes the test dispatcher the main one. */
    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    /** Puts the main dispatcher back. */
    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model whose state and addresses are being collected, as the screen does. */
    private fun TestScope.collectedViewModel(): AdminAccessViewModel {
        val viewModel =
            AdminAccessTestDoubles.viewModel(accounts = accounts, flow = flow, log = diagnostics.log)
        backgroundScope.launch(dispatcher) { viewModel.state.collect {} }
        backgroundScope.launch(dispatcher) { viewModel.browserUrls.collect { urls += it } }
        return viewModel
    }

    @Test
    fun `offers the admin sign-in only to a token refused the admin scopes`() =
        runTest(dispatcher) {
            val viewModel = collectedViewModel()
            assertTrue(viewModel.state.value.isGrantNeeded)

            accounts.active.value = AdminAccessTestDoubles.account(AdminAccess.Unknown)
            assertFalse(viewModel.state.value.isGrantNeeded)

            accounts.active.value = AdminAccessTestDoubles.account(AdminAccess.NotGranted)
            assertTrue(viewModel.state.value.isGrantNeeded)

            accounts.active.value = AdminAccessTestDoubles.account(AdminAccess.Granted)
            assertFalse(viewModel.state.value.isGrantNeeded)

            accounts.active.value = null
            assertFalse(viewModel.state.value.isGrantNeeded)
        }

    @Test
    fun `grant opens the browser once with an admin sign-in`() =
        runTest(dispatcher) {
            val viewModel = collectedViewModel()

            viewModel.grant()

            assertEquals(listOf(AdminAccessTestDoubles.AUTHORIZE_URL), urls)
            assertEquals(listOf(SignInAccess.Admin), flow.accesses)
            assertFalse(viewModel.state.value.isStarting)
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `a failed start says why, and the next one forgets it`() =
        runTest(dispatcher) {
            val success = flow.started
            flow.started = Outcome.Failure(SessionError.Unauthorized)
            val viewModel = collectedViewModel()

            viewModel.grant()

            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isStarting)
            assertEquals(emptyList(), urls)

            flow.started = success
            viewModel.grant()

            assertNull(viewModel.state.value.error)
            assertEquals(listOf(AdminAccessTestDoubles.AUTHORIZE_URL), urls)
        }

    @Test
    fun `a second grant while one is starting does nothing`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            flow.gate = gate
            val viewModel = collectedViewModel()

            viewModel.grant()
            assertTrue(viewModel.state.value.isStarting)
            viewModel.grant()
            gate.complete(Unit)

            assertEquals(1, flow.accesses.size)
            assertEquals(1, urls.size)
            assertFalse(viewModel.state.value.isStarting)
        }

    @Test
    fun `grant without an account starts nothing`() =
        runTest(dispatcher) {
            accounts.active.value = null
            val viewModel = collectedViewModel()

            viewModel.grant()

            assertEquals(emptyList(), flow.accesses)
            assertFalse(viewModel.state.value.isStarting)
        }
}
