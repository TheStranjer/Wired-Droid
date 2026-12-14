package zone.thewired.droid.feature.admin.connected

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
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.AdminSamples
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

/** Tests what the Connected status view model asks for and keeps. */
@OptIn(ExperimentalCoroutinesApi::class)
class ConnectedStatusViewModelTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The dispatcher that stands in for the main one. */
    private val dispatcher = StandardTestDispatcher()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** Points the main dispatcher at the test one and serves the sample report. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.admin.connected.status = { Outcome.Success(AdminSamples.connectedStatus()) }
    }

    /** Puts the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model of the test account that has finished its first load. */
    private fun TestScope.loaded(sessions: SessionProvider = SessionProvider { session }): ConnectedStatusViewModel {
        val viewModel =
            ConnectedStatusViewModel(account = key.storageKey, sessions = sessions, log = diagnostics.log)
        runCurrent()
        return viewModel
    }

    @Test
    fun `shows the server's report`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            assertEquals(AdminSamples.connectedStatus(), viewModel.state.value.status)
            assertFalse(viewModel.state.value.isLoading)
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `a failed load keeps the error and a refresh tries again`() =
        runTest(dispatcher) {
            session.admin.connected.status = { Outcome.Failure(SessionError.Forbidden) }
            val viewModel = loaded()
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isLoading)
            session.admin.connected.status = { Outcome.Success(AdminSamples.connectedStatus()) }
            viewModel.reload()
            assertTrue(viewModel.state.value.isLoading)
            runCurrent()
            assertNull(viewModel.state.value.error)
            assertEquals(AdminSamples.connectedStatus(), viewModel.state.value.status)
            assertEquals(2, session.admin.connected.calls.size)
        }

    @Test
    fun `without a session the account counts as signed out`() =
        runTest(dispatcher) {
            val viewModel = loaded(sessions = SessionProvider { null })
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            assertTrue(
                session.admin.connected.calls
                    .isEmpty(),
            )
        }
}
