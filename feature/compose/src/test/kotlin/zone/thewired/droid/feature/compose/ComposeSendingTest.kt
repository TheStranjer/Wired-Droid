package zone.thewired.droid.feature.compose

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ComposeSendingTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val published = SampleData.post("99")

    /** The idempotency key of each draft the server was asked to publish. */
    private val keys = mutableListOf<String?>()

    /** What the server answers to the next publish calls, in order; once used up, they succeed. */
    private val answers = ArrayDeque<Outcome<Post>>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.publishing.publish = { draft ->
            keys += draft.idempotencyKey
            answers.removeFirstOrNull() ?: Outcome.Success(published)
        }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A composer with `hello` typed, ready to send. */
    private fun TestScope.composing(): ComposeViewModel {
        val viewModel =
            ComposeViewModel(
                account = key.storageKey,
                replyToId = null,
                quoteId = null,
                dependencies =
                    ComposeTestDoubles.dependencies(
                        sessions = SessionProvider { session },
                        accounts = ComposeTestDoubles.FakeAccountRepository(listOf(account())),
                        log = diagnostics.log,
                    ),
                savedState = SavedStateHandle(),
            )
        advanceUntilIdle()
        typeInto(viewModel.textField, "hello")
        return viewModel
    }

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: ComposeViewModel): List<ComposeEvent> {
        val events = mutableListOf<ComposeEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** Sends the draft and lets the answer arrive. */
    private fun TestScope.sendAndSettle(viewModel: ComposeViewModel) {
        viewModel.send()
        advanceUntilIdle()
    }

    @Test
    fun `a retry after a lost answer sends the same idempotency key`() =
        runTest(dispatcher) {
            answers += Outcome.Failure(SessionError.Network("timeout"))
            val viewModel = composing()
            sendAndSettle(viewModel)
            sendAndSettle(viewModel)
            assertEquals(2, keys.size)
            assertTrue(!keys[0].isNullOrBlank())
            assertEquals(keys[0], keys[1])
        }

    @Test
    fun `a failure the server answered gets a new key for the next send`() =
        runTest(dispatcher) {
            answers += Outcome.Failure(SessionError.Server(status = 422, message = "x"))
            val viewModel = composing()
            sendAndSettle(viewModel)
            sendAndSettle(viewModel)
            assertEquals(2, keys.size)
            assertNotEquals(keys[0], keys[1])
        }

    @Test
    fun `sending again clears the failure`() =
        runTest(dispatcher) {
            answers += Outcome.Failure(SessionError.NotFound)
            val viewModel = composing()
            sendAndSettle(viewModel)
            assertEquals(SessionError.NotFound, viewModel.state.value.sendFailure)
            val answer = CompletableDeferred<Outcome<Post>>()
            session.publishing.publish = { answer.await() }
            viewModel.send()
            runCurrent()
            assertTrue(viewModel.state.value.isSending)
            assertNull(viewModel.state.value.sendFailure)
            answer.complete(Outcome.Success(published))
            advanceUntilIdle()
        }

    @Test
    fun `dismissing the failure clears it`() =
        runTest(dispatcher) {
            answers += Outcome.Failure(SessionError.NotFound)
            val viewModel = composing()
            sendAndSettle(viewModel)
            viewModel.dismissSendFailure()
            assertNull(viewModel.state.value.sendFailure)
        }

    @Test
    fun `only a success closes the composer`() =
        runTest(dispatcher) {
            answers += Outcome.Failure(SessionError.NotFound)
            val viewModel = composing()
            val events = collectEvents(viewModel)
            sendAndSettle(viewModel)
            assertEquals(emptyList(), events)
            sendAndSettle(viewModel)
            assertEquals(listOf<ComposeEvent>(ComposeEvent.Sent(published)), events)
        }
}
