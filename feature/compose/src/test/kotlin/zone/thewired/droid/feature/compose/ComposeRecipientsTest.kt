package zone.thewired.droid.feature.compose

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostDraft
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import zone.thewired.droid.feature.compose.ComposeTestDoubles.target
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Choosing who an addressed reply goes to, through the view model. */
@OptIn(ExperimentalCoroutinesApi::class)
class ComposeRecipientsTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val drafts = mutableListOf<PostDraft>()
    private val lain = Handle("lain", "wired.example")
    private val alice = Handle("alice", "a.example")
    private val bob = Handle("Bob", "b.example")
    private val addressing = account(features = setOf(Capability.ExplicitAddressing))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.publishing.publish = { draft ->
            drafts += draft.copy(idempotencyKey = null)
            Outcome.Success(SampleData.post("99"))
        }
        val thread =
            PostThread(
                ancestors = emptyList(),
                focus = target(mentions = listOf(alice, bob)),
                descendants = emptyList(),
            )
        session.timelines.thread = { Outcome.Success(thread) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model replying to the post `7` as [stored], once everything has loaded. */
    private fun TestScope.replying(stored: StoredAccount = addressing): ComposeViewModel {
        val viewModel =
            ComposeViewModel(
                account = key.storageKey,
                replyToId = "7",
                quoteId = null,
                dependencies =
                    ComposeTestDoubles.dependencies(
                        sessions = { session },
                        accounts = ComposeTestDoubles.FakeAccountRepository(listOf(stored)),
                        log = diagnostics.log,
                    ),
                savedState = SavedStateHandle(),
            )
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun `an addressed reply starts with every recipient ticked`() =
        runTest(dispatcher) {
            val state = replying().state.value
            assertEquals(listOf(lain, alice, bob), state.replyRecipients)
            assertEquals(listOf(lain, alice, bob), state.addressed)
        }

    @Test
    fun `toggling a recipient drops it and toggling again adds it back in place`() =
        runTest(dispatcher) {
            val viewModel = replying()
            viewModel.toggleRecipient(alice)
            assertEquals(listOf(lain, bob), viewModel.state.value.addressed)
            viewModel.toggleRecipient(alice)
            assertEquals(listOf(lain, alice, bob), viewModel.state.value.addressed)
        }

    @Test
    fun `a dropped recipient is not sent`() =
        runTest(dispatcher) {
            val viewModel = replying()
            viewModel.toggleRecipient(bob)
            typeInto(viewModel.textField, "hi")
            viewModel.send()
            advanceUntilIdle()
            assertEquals(listOf(lain, alice), drafts.single().addressed)
        }

    @Test
    fun `toggling an account that is not a recipient changes nothing`() =
        runTest(dispatcher) {
            val viewModel = replying()
            viewModel.toggleRecipient(Handle("eve", "e.example"))
            assertEquals(listOf(lain, alice, bob), viewModel.state.value.addressed)
        }

    @Test
    fun `a reply whose server cannot address outside the text has no recipients to choose`() =
        runTest(dispatcher) {
            val viewModel = replying(stored = account())
            assertEquals(emptyList(), viewModel.state.value.replyRecipients)
        }
}
