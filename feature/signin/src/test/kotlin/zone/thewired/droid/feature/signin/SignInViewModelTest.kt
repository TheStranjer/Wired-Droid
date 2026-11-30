package zone.thewired.droid.feature.signin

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
import zone.thewired.droid.core.data.signin.BeginResult
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.ServerSoftware
import zone.thewired.droid.core.protocol.UnsupportedReason
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.feature.signin.SignInTestDoubles.FakeStarter
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SignInViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private val silent = LogSink { _, _, _ -> }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Collects the view model's events, as a screen would, into the returned list. */
    private fun TestScope.collectEvents(viewModel: SignInViewModel): List<SignInEvent> {
        val events = mutableListOf<SignInEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** Types [address], connects, and lets the check run to its end. */
    private fun TestScope.connectTo(
        viewModel: SignInViewModel,
        address: String = "example.social",
    ) {
        viewModel.onAddressChange(address)
        viewModel.connect()
        runCurrent()
    }

    @Test
    fun `starts idle with an empty address`() =
        runTest(dispatcher) {
            assertEquals(SignInUiState(), SignInViewModel(FakeStarter(), silent).state.value)
        }

    @Test
    fun `an address that is not a server is invalid and nothing is checked`() =
        runTest(dispatcher) {
            val starter = FakeStarter()
            val viewModel = SignInViewModel(starter, silent)
            connectTo(viewModel, address = "not a server!")
            assertEquals(SignInStatus.InvalidAddress, viewModel.state.value.status)
            assertEquals("not a server!", viewModel.state.value.address)
            assertTrue(starter.servers.isEmpty())
        }

    @Test
    fun `checks the server and then opens the browser`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            val starter = FakeStarter(result = BeginResult.OpenBrowser(url = AUTHORIZE_URL), gate = gate)
            val viewModel = SignInViewModel(starter, silent)
            val events = collectEvents(viewModel)
            connectTo(viewModel, address = " https://Example.Social/ ")
            assertEquals(SignInStatus.Checking, viewModel.state.value.status)
            assertEquals(listOf(ServerAddress("example.social")), starter.servers)
            assertTrue(events.isEmpty())
            gate.complete(Unit)
            runCurrent()
            assertEquals(listOf<SignInEvent>(SignInEvent.OpenBrowser(url = AUTHORIZE_URL)), events)
            assertEquals(SignInStatus.Idle, viewModel.state.value.status)
        }

    @Test
    fun `reports every reason a server is unsupported`() =
        runTest(dispatcher) {
            val reasons =
                listOf(
                    UnsupportedReason.UnknownSoftware(ServerSoftware(name = "gnusocial", version = "1.0")),
                    UnsupportedReason.SoftwareTooOld(ServerSoftware(name = "mastodon", version = "3.0"), "4.2"),
                    UnsupportedReason.Unreachable(detail = "timeout"),
                )
            val viewModel = SignInViewModel(FakeStarter(result = BeginResult.Unsupported(reasons)), silent)
            connectTo(viewModel)
            assertEquals(SignInStatus.Unsupported(reasons), viewModel.state.value.status)
        }

    @Test
    fun `reports why the sign in failed`() =
        runTest(dispatcher) {
            val error = SessionError.Network(detail = "connection reset")
            val viewModel = SignInViewModel(FakeStarter(result = BeginResult.Failed(error)), silent)
            connectTo(viewModel)
            assertEquals(SignInStatus.Failed(error), viewModel.state.value.status)
        }

    @Test
    fun `typing keeps the address and clears the status`() =
        runTest(dispatcher) {
            val viewModel = SignInViewModel(FakeStarter(), silent)
            connectTo(viewModel, address = "nope!")
            viewModel.onAddressChange("nope!x")
            assertEquals(SignInUiState(address = "nope!x", status = SignInStatus.Idle), viewModel.state.value)
        }

    @Test
    fun `typing while checking drops the answer`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            val starter = FakeStarter(result = BeginResult.OpenBrowser(url = AUTHORIZE_URL), gate = gate)
            val viewModel = SignInViewModel(starter, silent)
            val events = collectEvents(viewModel)
            connectTo(viewModel)
            viewModel.onAddressChange("other.example")
            gate.complete(Unit)
            runCurrent()
            assertEquals(SignInUiState(address = "other.example", status = SignInStatus.Idle), viewModel.state.value)
            assertTrue(events.isEmpty())
        }

    @Test
    fun `leaves breadcrumbs for each way a connect ends`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val recording = LogSink { _, _, message -> lines += message }
            val results =
                listOf(
                    BeginResult.OpenBrowser(url = AUTHORIZE_URL),
                    BeginResult.Unsupported(reasons = emptyList()),
                    BeginResult.Failed(SessionError.Network(detail = "connection reset")),
                )
            results.forEach { connectTo(SignInViewModel(FakeStarter(result = it), recording)) }
            assertTrue("connect requested (https://example.social)" in lines)
            assertTrue("browser opens" in lines)
            assertTrue("server unsupported" in lines)
            assertTrue(lines.any { it.startsWith("connect failed: ") })
            assertTrue(lines.none { AUTHORIZE_URL in it })
        }

    @Test
    fun `connecting again while checking asks only once`() =
        runTest(dispatcher) {
            val starter = FakeStarter(gate = CompletableDeferred())
            val viewModel = SignInViewModel(starter, silent)
            connectTo(viewModel)
            viewModel.connect()
            runCurrent()
            assertEquals(1, starter.servers.size)
            assertEquals(SignInStatus.Checking, viewModel.state.value.status)
        }
}

/** The page a successful sign-in start asks the screen to open. */
private const val AUTHORIZE_URL = "https://example.social/authorize"
