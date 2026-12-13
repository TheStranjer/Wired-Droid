package zone.thewired.droid.feature.admin.relays

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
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

/** Tests what the relays view model loads, follows and unfollows. */
@OptIn(ExperimentalCoroutinesApi::class)
class RelaysViewModelTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The dispatcher that stands in for the main one. */
    private val dispatcher = StandardTestDispatcher()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** Points the main dispatcher at the test one and serves two relays that accept any change. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.admin.relays.relays = { Outcome.Success(RelaysFixtures.relays) }
        session.admin.relays.follow = { Outcome.Success(AdminSamples.relay(it, false)) }
        session.admin.relays.unfollow = { _, _ -> Outcome.Success(Unit) }
    }

    /** Puts the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model of the test account. */
    private fun newViewModel(sessions: SessionProvider = SessionProvider { session }) =
        RelaysViewModel(account = key.storageKey, sessions = sessions, log = diagnostics.log)

    /** A view model of the test account that has finished its first load. */
    private fun TestScope.loaded(): RelaysViewModel {
        val viewModel = newViewModel()
        runCurrent()
        return viewModel
    }

    /** The calls made after the first load. */
    private fun changes(): List<String> =
        session.admin.relays.calls
            .drop(1)

    @Test
    fun `loads the relays`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            assertEquals(RelaysFixtures.relays, viewModel.state.value.relays)
            assertFalse(viewModel.state.value.isLoading)
            assertEquals(listOf("relays"), session.admin.relays.calls)
        }

    @Test
    fun `a failed load keeps the error and a reload tries again`() =
        runTest(dispatcher) {
            session.admin.relays.relays = { Outcome.Failure(SessionError.Forbidden) }
            val viewModel = loaded()
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isLoading)
            session.admin.relays.relays = { Outcome.Success(RelaysFixtures.relays) }
            viewModel.reload()
            assertTrue(viewModel.state.value.isLoading)
            runCurrent()
            assertNull(viewModel.state.value.error)
            assertEquals(RelaysFixtures.relays, viewModel.state.value.relays)
        }

    @Test
    fun `follows the typed relay and lists it`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            viewModel.address.setTextAndPlaceCursorAtEnd(" https://new.example/actor ")
            viewModel.follow()
            assertTrue(viewModel.state.value.isBusy)
            runCurrent()
            assertEquals(listOf("follow https://new.example/actor"), changes())
            val followed = AdminSamples.relay("https://new.example/actor", false)
            assertEquals(RelaysFixtures.relays + followed, viewModel.state.value.relays)
            assertEquals("", viewModel.address.text.toString())
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `following a relay already listed replaces it`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            viewModel.address.setTextAndPlaceCursorAtEnd(RelaysFixtures.accepted.actor)
            viewModel.follow()
            runCurrent()
            val replaced = RelaysFixtures.accepted.copy(isFollowedBack = false)
            assertEquals(listOf(RelaysFixtures.pending, replaced), viewModel.state.value.relays)
        }

    @Test
    fun `a blank address follows nothing`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            viewModel.address.setTextAndPlaceCursorAtEnd("   ")
            viewModel.follow()
            runCurrent()
            assertTrue(changes().isEmpty())
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `a refused follow keeps the address and shows the reason`() =
        runTest(dispatcher) {
            val refusal = SessionError.Server(400, "Could not fetch the relay")
            session.admin.relays.follow = { Outcome.Failure(refusal) }
            val viewModel = loaded()
            viewModel.address.setTextAndPlaceCursorAtEnd("relay.example")
            viewModel.follow()
            runCurrent()
            assertEquals(refusal, viewModel.state.value.error)
            assertEquals("relay.example", viewModel.address.text.toString())
            assertEquals(RelaysFixtures.relays, viewModel.state.value.relays)
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `unfollows a relay`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            viewModel.unfollow(RelaysFixtures.accepted, false)
            assertTrue(viewModel.state.value.isBusy)
            runCurrent()
            assertEquals(listOf("unfollow https://relay.example/actor false"), changes())
            assertEquals(listOf(RelaysFixtures.pending), viewModel.state.value.relays)
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `a forced unfollow says so`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            viewModel.unfollow(RelaysFixtures.accepted, true)
            runCurrent()
            assertEquals(listOf("unfollow https://relay.example/actor true"), changes())
        }

    @Test
    fun `changes wait for each other`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            viewModel.unfollow(RelaysFixtures.accepted, false)
            viewModel.unfollow(RelaysFixtures.pending, false)
            runCurrent()
            assertEquals(listOf("unfollow https://relay.example/actor false"), changes())
        }

    @Test
    fun `dismissing clears the error`() =
        runTest(dispatcher) {
            session.admin.relays.relays = { Outcome.Failure(SessionError.Forbidden) }
            val viewModel = loaded()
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
                session.admin.relays.calls
                    .isEmpty(),
            )
        }
}
