package zone.thewired.droid.feature.signin

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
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
import zone.thewired.droid.core.data.signin.BeginResult
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.ServerSoftware
import zone.thewired.droid.core.protocol.UnsupportedReason
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.feature.signin.SignInTestDoubles.FakeStarter
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SignInViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** A view model over [starter] that logs to [log] and keeps its state in [savedState]. */
    private fun viewModelOf(
        starter: SignInStarter,
        log: LogSink = diagnostics.log,
        savedState: SavedStateHandle = SavedStateHandle(),
    ) = SignInViewModel(starter, log, savedState)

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

    /** Types [text] into the view model's field and lets the view model notice the edit. */
    private fun TestScope.type(
        viewModel: SignInViewModel,
        text: String,
    ) {
        viewModel.address.setTextAndPlaceCursorAtEnd(text)
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    /** Types [address], connects, and lets the check run to its end. */
    private fun TestScope.connectTo(
        viewModel: SignInViewModel,
        address: String = "example.social",
    ) {
        type(viewModel, address)
        viewModel.connect()
        runCurrent()
    }

    @Test
    fun `starts idle with an empty address`() =
        runTest(dispatcher) {
            val viewModel = viewModelOf(FakeStarter())
            assertEquals(SignInUiState(), viewModel.state.value)
            assertEquals("", viewModel.address.text.toString())
        }

    @Test
    fun `typing an address and connecting begins with that server`() =
        runTest(dispatcher) {
            val starter = FakeStarter()
            val viewModel = viewModelOf(starter)
            runCurrent()
            connectTo(viewModel, address = "wired1.test")
            assertEquals(listOf(ServerAddress("wired1.test")), starter.servers)
        }

    @Test
    fun `the initial text is in the field and does not reset a status`() =
        runTest(dispatcher) {
            val savedState = SavedStateHandle(mapOf("address" to "not a server!"))
            val viewModel = viewModelOf(FakeStarter(), savedState = savedState)
            assertEquals("not a server!", viewModel.address.text.toString())
            viewModel.connect()
            runCurrent()
            assertEquals(SignInStatus.InvalidAddress, viewModel.state.value.status)
            Snapshot.sendApplyNotifications()
            runCurrent()
            assertEquals(SignInStatus.InvalidAddress, viewModel.state.value.status)
        }

    @Test
    fun `an address that is not a server is invalid and nothing is checked`() =
        runTest(dispatcher) {
            val starter = FakeStarter()
            val viewModel = viewModelOf(starter)
            connectTo(viewModel, address = "not a server!")
            assertEquals(SignInStatus.InvalidAddress, viewModel.state.value.status)
            assertEquals("not a server!", viewModel.address.text.toString())
            assertTrue(starter.servers.isEmpty())
        }

    @Test
    fun `checks the server and then opens the browser`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            val starter = FakeStarter(result = BeginResult.OpenBrowser(url = AUTHORIZE_URL), gate = gate)
            val viewModel = viewModelOf(starter)
            val events = collectEvents(viewModel)
            connectTo(viewModel, address = " https://Example.Social/ ")
            assertEquals(SignInStatus.Checking, viewModel.state.value.status)
            assertEquals(listOf(ServerAddress("example.social")), starter.servers)
            assertTrue(events.isEmpty())
            gate.complete(Unit)
            runCurrent()
            assertEquals(listOf<SignInEvent>(SignInEvent.OpenBrowser(url = AUTHORIZE_URL)), events)
            assertEquals(SignInStatus.WaitingForBrowser, viewModel.state.value.status)
        }

    @Test
    fun `opening the browser leaves the screen waiting for it`() =
        runTest(dispatcher) {
            val viewModel = viewModelOf(FakeStarter(result = BeginResult.OpenBrowser(url = AUTHORIZE_URL)))
            val events = collectEvents(viewModel)
            connectTo(viewModel)
            assertEquals(SignInStatus.WaitingForBrowser, viewModel.state.value.status)
            assertEquals(listOf<SignInEvent>(SignInEvent.OpenBrowser(url = AUTHORIZE_URL)), events)
        }

    @Test
    fun `connect works again while waiting`() =
        runTest(dispatcher) {
            val starter = FakeStarter(result = BeginResult.OpenBrowser(url = AUTHORIZE_URL))
            val viewModel = viewModelOf(starter)
            val events = collectEvents(viewModel)
            connectTo(viewModel)
            viewModel.connect()
            runCurrent()
            assertEquals(2, starter.servers.size)
            assertEquals(2, events.size)
            assertEquals(SignInStatus.WaitingForBrowser, viewModel.state.value.status)
        }

    @Test
    fun `the typed address survives a new view model`() =
        runTest(dispatcher) {
            val savedState = SavedStateHandle()
            val first = viewModelOf(FakeStarter(), savedState = savedState)
            runCurrent()
            type(first, "example.social")
            val recreated = viewModelOf(FakeStarter(), savedState = savedState)
            assertEquals("example.social", recreated.address.text.toString())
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
            val viewModel = viewModelOf(FakeStarter(result = BeginResult.Unsupported(reasons)))
            connectTo(viewModel)
            assertEquals(SignInStatus.Unsupported(reasons), viewModel.state.value.status)
        }

    @Test
    fun `reports why the sign in failed`() =
        runTest(dispatcher) {
            val error = SessionError.Network(detail = "connection reset")
            val viewModel = viewModelOf(FakeStarter(result = BeginResult.Failed(error)))
            connectTo(viewModel)
            assertEquals(SignInStatus.Failed(error), viewModel.state.value.status)
        }

    @Test
    fun `typing keeps the address and clears the status`() =
        runTest(dispatcher) {
            val viewModel = viewModelOf(FakeStarter())
            connectTo(viewModel, address = "nope!")
            type(viewModel, "nope!x")
            assertEquals(SignInUiState(status = SignInStatus.Idle), viewModel.state.value)
            assertEquals("nope!x", viewModel.address.text.toString())
        }

    @Test
    fun `typing while checking drops the answer`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            val starter = FakeStarter(result = BeginResult.OpenBrowser(url = AUTHORIZE_URL), gate = gate)
            val viewModel = viewModelOf(starter)
            val events = collectEvents(viewModel)
            connectTo(viewModel)
            type(viewModel, "other.example")
            gate.complete(Unit)
            runCurrent()
            assertEquals(SignInUiState(status = SignInStatus.Idle), viewModel.state.value)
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
            results.forEach { connectTo(viewModelOf(FakeStarter(result = it), recording)) }
            assertTrue("connect requested (https://example.social)" in lines)
            assertTrue("browser opens" in lines)
            assertTrue("server unsupported" in lines)
            assertTrue(lines.any { it.startsWith("connect failed: ") })
            assertTrue(lines.none { AUTHORIZE_URL in it })
        }

    /** Signs in again to [AGAIN_ADDRESS] and lets the field report the filled-in text. */
    private fun TestScope.signInAgain(viewModel: SignInViewModel) {
        viewModel.signInAgainTo(AGAIN_ADDRESS)
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    @Test
    fun `signing in again connects to the address at once`() =
        runTest(dispatcher) {
            val starter = FakeStarter(result = BeginResult.OpenBrowser(url = AUTHORIZE_URL))
            val viewModel = viewModelOf(starter)
            val events = collectEvents(viewModel)
            signInAgain(viewModel)
            assertEquals(listOf(ServerAddress("example.social")), starter.servers)
            assertEquals(listOf<SignInEvent>(SignInEvent.OpenBrowser(url = AUTHORIZE_URL)), events)
            assertEquals(SignInStatus.WaitingForBrowser, viewModel.state.value.status)
            assertEquals(AGAIN_ADDRESS, viewModel.address.text.toString())
        }

    @Test
    fun `signing in again runs once per view model`() =
        runTest(dispatcher) {
            val starter = FakeStarter()
            val savedState = SavedStateHandle()
            val first = viewModelOf(starter, savedState = savedState)
            runCurrent()
            signInAgain(first)
            signInAgain(first)
            val recreated = viewModelOf(starter, savedState = savedState)
            runCurrent()
            signInAgain(recreated)
            assertEquals(1, starter.servers.size)
            assertEquals(AGAIN_ADDRESS, recreated.address.text.toString())
        }

    @Test
    fun `typing after signing in again counts as an edit`() =
        runTest(dispatcher) {
            val viewModel = viewModelOf(FakeStarter(result = BeginResult.OpenBrowser(url = AUTHORIZE_URL)))
            runCurrent()
            signInAgain(viewModel)
            type(viewModel, "other.social")
            assertEquals(SignInStatus.Idle, viewModel.state.value.status)
        }

    @Test
    fun `connecting again while checking asks only once`() =
        runTest(dispatcher) {
            val starter = FakeStarter(gate = CompletableDeferred())
            val viewModel = viewModelOf(starter)
            connectTo(viewModel)
            viewModel.connect()
            runCurrent()
            assertEquals(1, starter.servers.size)
            assertEquals(SignInStatus.Checking, viewModel.state.value.status)
        }
}

/** The page a successful sign-in start asks the screen to open. */
private const val AUTHORIZE_URL = "https://example.social/authorize"

/** The server an account signs in again to. */
private const val AGAIN_ADDRESS = "https://example.social"
