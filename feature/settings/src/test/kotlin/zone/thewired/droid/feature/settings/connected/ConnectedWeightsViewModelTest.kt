package zone.thewired.droid.feature.settings.connected

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.ranking.ModelSharing
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.settings.connected.ConnectedDoubles.MemoryModels
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectedWeightsViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key, Capabilities(setOf(Capability.ConnectedTimeline)))
    private val weights = ConnectedWeights(affinity = 1.5, exploration = 0.3)
    private val sent = mutableListOf<ConnectedWeights>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.discovery.connectedWeights = { Outcome.Success(weights) }
        session.discovery.saveConnectedWeights = { asked ->
            sent += asked
            Outcome.Success(asked)
        }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(sessions: SessionProvider = SessionProvider { session }) =
        ConnectedWeightsViewModel(
            account = key.storageKey,
            sessions = sessions,
            connected = ConnectedPreferencesRepository(sessions = sessions, log = diagnostics.log),
            sharing = ModelSharing(sessions, MemoryModels(), diagnostics.log),
            log = diagnostics.log,
        )

    private fun isLogged(message: String): Boolean = diagnostics.log.entries.any { it.message == message }

    @Test
    fun `loads the account's weights`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(ConnectedWeightsUiState(), viewModel.state.value)
            runCurrent()
            assertEquals(ConnectedWeightsUiState(isLoading = false, weights = weights), viewModel.state.value)
            assertEquals(listOf("connectedPreferences", "connectedWeights"), session.discovery.calls.sorted())
            assertTrue(isLogged("weights arrived"))
        }

    @Test
    fun `a server without the connected timeline is not asked`() =
        runTest(dispatcher) {
            val plain = FakeAccountSession(key, Capabilities.NONE)
            val viewModel = newViewModel(SessionProvider { plain })
            runCurrent()
            assertEquals(ConnectedWeightsUiState(isLoading = false, isSupported = false), viewModel.state.value)
            assertEquals(listOf("connectedPreferences"), plain.discovery.calls)
            assertTrue(isLogged("weights skipped: no connected timeline"))
        }

    @Test
    fun `without a session the reader is signed out`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(SessionProvider { null })
            runCurrent()
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
        }

    @Test
    fun `a failed load shows why and loads again on retry`() =
        runTest(dispatcher) {
            session.discovery.connectedWeights = { Outcome.Failure(SessionError.Network("offline")) }
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(SessionError.Network("offline"), viewModel.state.value.error)
            session.discovery.connectedWeights = { Outcome.Success(weights) }
            viewModel.load()
            runCurrent()
            assertEquals(weights, viewModel.state.value.weights)
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `moving a slider changes the value without saving`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.preview(ConnectedWeight.Velocity, 2.0000000476837158)
            runCurrent()
            assertEquals(
                2.0,
                viewModel.state.value.weights
                    ?.velocity,
            )
            assertEquals(listOf("connectedPreferences", "connectedWeights"), session.discovery.calls.sorted())
        }

    @Test
    fun `letting go saves and keeps the server's answer`() =
        runTest(dispatcher) {
            session.discovery.saveConnectedWeights = { Outcome.Success(it.copy(replies = 0.5)) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.preview(ConnectedWeight.Replies, 0.6)
            viewModel.save()
            runCurrent()
            assertEquals(weights.copy(replies = 0.5), viewModel.state.value.weights)
            assertEquals("saveConnectedWeights", session.discovery.calls.last())
            assertTrue(isLogged("weights saved"))
        }

    @Test
    fun `a failed save goes back to the last kept weights`() =
        runTest(dispatcher) {
            val failure = SessionError.Server(status = 422, message = "exploration must be between 0 and 0.5")
            session.discovery.saveConnectedWeights = { Outcome.Failure(failure) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.preview(ConnectedWeight.Exploration, 0.4)
            viewModel.save()
            runCurrent()
            assertEquals(weights, viewModel.state.value.weights)
            assertEquals(failure, viewModel.state.value.error)
            viewModel.dismissError()
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `reset saves the defaults`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.reset()
            runCurrent()
            assertEquals(listOf(ConnectedWeights()), sent)
            assertEquals(ConnectedWeights(), viewModel.state.value.weights)
        }

    @Test
    fun `nothing to save or reset before the weights load`() =
        runTest(dispatcher) {
            val plain = FakeAccountSession(key, Capabilities.NONE)
            val viewModel = newViewModel(SessionProvider { plain })
            runCurrent()
            viewModel.save()
            viewModel.reset()
            runCurrent()
            assertEquals(listOf("connectedPreferences"), plain.discovery.calls)
            assertNull(viewModel.state.value.weights)
        }
}
