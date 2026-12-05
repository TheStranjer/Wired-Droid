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
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PollDraft
import zone.thewired.droid.core.protocol.session.PostDraft
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ComposePollTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val drafts = mutableListOf<PostDraft>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.publishing.publish = { draft ->
            drafts += draft.copy(idempotencyKey = null)
            Outcome.Success(SampleData.post("99"))
        }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.newViewModel(
        limits: ServerLimits = ServerLimits.DEFAULT,
        features: Set<Capability> = setOf(Capability.Polls),
    ): ComposeViewModel {
        val viewModel =
            ComposeViewModel(
                account = key.storageKey,
                replyToId = null,
                quoteId = null,
                dependencies =
                    ComposeTestDoubles.dependencies(
                        sessions = { session },
                        accounts =
                            ComposeTestDoubles.FakeAccountRepository(
                                listOf(account(features = features, limits = limits)),
                            ),
                        log = diagnostics.log,
                    ),
                savedState = SavedStateHandle(),
            )
        advanceUntilIdle()
        return viewModel
    }

    private fun ComposeViewModel.poll(): PollEditorState = checkNotNull(state.value.poll)

    @Test
    fun `starts a poll with two empty options open for a day`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertNull(viewModel.state.value.poll)
            viewModel.addPoll()
            assertEquals(PollEditorState(listOf("", ""), 86_400, isMultipleChoice = false), viewModel.poll())
            viewModel.setOption(0, "keep")
            viewModel.addPoll()
            assertEquals(listOf("keep", ""), viewModel.poll().options)
        }

    @Test
    fun `the default duration is moved into the range of the server`() =
        runTest(dispatcher) {
            val short = newViewModel(ServerLimits.DEFAULT.copy(maxPollExpirationSeconds = 3_600))
            short.addPoll()
            assertEquals(3_600, short.poll().durationSeconds)
            val long = newViewModel(ServerLimits.DEFAULT.copy(minPollExpirationSeconds = 259_200))
            long.addPoll()
            assertEquals(259_200, long.poll().durationSeconds)
        }

    @Test
    fun `a server without polls offers none`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(features = emptySet())
            assertFalse(viewModel.state.value.isPollAllowed)
            viewModel.addPoll()
            assertNull(viewModel.state.value.poll)
        }

    @Test
    fun `drops the poll`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.addPoll()
            assertFalse(viewModel.state.value.isPollAllowed)
            viewModel.removePoll()
            assertNull(viewModel.state.value.poll)
            assertTrue(viewModel.state.value.isPollAllowed)
        }

    @Test
    fun `cuts an option to the length the server allows, counting code points`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(ServerLimits.DEFAULT.copy(maxPollOptionCharacters = 3))
            viewModel.addPoll()
            viewModel.setOption(0, "abcdef")
            viewModel.setOption(1, "a😀😀😀")
            assertEquals(listOf("abc", "a😀😀"), viewModel.poll().options)
            viewModel.setOption(1, "ab")
            assertEquals(listOf("abc", "ab"), viewModel.poll().options)
        }

    @Test
    fun `ignores an option that does not exist`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.addPoll()
            viewModel.setOption(2, "x")
            viewModel.setOption(-1, "x")
            viewModel.removeOption(5)
            assertEquals(listOf("", ""), viewModel.poll().options)
        }

    @Test
    fun `adds options up to the limit and removes them down to two`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(ServerLimits.DEFAULT.copy(maxPollOptions = 3))
            viewModel.addPoll()
            viewModel.setOption(0, "a")
            viewModel.setOption(1, "b")
            viewModel.addOption()
            viewModel.setOption(2, "c")
            viewModel.addOption()
            assertEquals(listOf("a", "b", "c"), viewModel.poll().options)
            viewModel.removeOption(1)
            assertEquals(listOf("a", "c"), viewModel.poll().options)
            viewModel.removeOption(0)
            assertEquals(listOf("a", "c"), viewModel.poll().options)
        }

    @Test
    fun `sets the duration within the range of the server`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(ServerLimits.DEFAULT.copy(maxPollExpirationSeconds = 604_800))
            viewModel.addPoll()
            viewModel.setDuration(3_600)
            assertEquals(3_600, viewModel.poll().durationSeconds)
            viewModel.setDuration(10)
            assertEquals(300, viewModel.poll().durationSeconds)
            viewModel.setDuration(10_000_000)
            assertEquals(604_800, viewModel.poll().durationSeconds)
        }

    @Test
    fun `offers the durations the server allows`() {
        assertEquals(
            listOf(300, 1_800, 3_600, 21_600, 86_400, 259_200, 604_800),
            ServerLimits.DEFAULT.pollDurations(),
        )
        val limits = ServerLimits.DEFAULT.copy(minPollExpirationSeconds = 3_600, maxPollExpirationSeconds = 86_400)
        assertEquals(listOf(3_600, 21_600, 86_400), limits.pollDurations())
    }

    @Test
    fun `flips multiple choice`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.addPoll()
            viewModel.toggleMultiple()
            assertTrue(viewModel.poll().isMultipleChoice)
            viewModel.toggleMultiple()
            assertFalse(viewModel.poll().isMultipleChoice)
        }

    @Test
    fun `editing a poll that is not there changes nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val before = viewModel.state.value
            viewModel.setOption(0, "x")
            viewModel.addOption()
            viewModel.removeOption(0)
            viewModel.setDuration(3_600)
            viewModel.toggleMultiple()
            assertEquals(before, viewModel.state.value)
        }

    @Test
    fun `can send a poll only when every option has text`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            typeInto(viewModel.textField, "vote")
            viewModel.addPoll()
            assertFalse(viewModel.state.value.canSend())
            viewModel.setOption(0, "a")
            assertFalse(viewModel.state.value.canSend())
            viewModel.setOption(1, "  ")
            assertFalse(viewModel.state.value.canSend())
            viewModel.setOption(1, "b")
            assertTrue(viewModel.state.value.canSend())
            viewModel.addOption()
            assertFalse(viewModel.state.value.canSend())
            viewModel.removePoll()
            assertTrue(viewModel.state.value.canSend())
        }

    @Test
    fun `sends the poll with the draft`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            typeInto(viewModel.textField, "vote")
            viewModel.addPoll()
            viewModel.setOption(0, "yes")
            viewModel.setOption(1, "no")
            viewModel.setDuration(3_600)
            viewModel.toggleMultiple()
            viewModel.send()
            advanceUntilIdle()
            val poll = PollDraft(options = listOf("yes", "no"), expiresInSeconds = 3_600, isMultipleChoice = true)
            assertEquals(listOf(PostDraft(text = "vote", visibility = Visibility.Public, poll = poll)), drafts)
        }
}
