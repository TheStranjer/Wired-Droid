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
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostDraft
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import zone.thewired.droid.feature.compose.ComposeTestDoubles.target
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A reply whose target cannot be loaded, through the view model: it stays a reply and is never silently public. */
@OptIn(ExperimentalCoroutinesApi::class)
class ComposeReplyFailureTest {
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
        session.timelines.thread = { Outcome.Failure(SessionError.NotFound) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(replyToId: String? = "7") =
        ComposeViewModel(
            account = key.storageKey,
            replyToId = replyToId,
            quoteId = null,
            dependencies =
                ComposeTestDoubles.dependencies(
                    sessions = SessionProvider { session },
                    accounts = ComposeTestDoubles.FakeAccountRepository(listOf(account())),
                    log = diagnostics.log,
                ),
            savedState = SavedStateHandle(),
        )

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: ComposeViewModel): List<ComposeEvent> {
        val events = mutableListOf<ComposeEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** Lets the thread of the post `7` answer with the target. */
    private fun answerThread() {
        val thread = PostThread(ancestors = emptyList(), focus = target(), descendants = emptyList())
        session.timelines.thread = { Outcome.Success(thread) }
    }

    /** A reply whose target failed to load, with `hi` typed. */
    private fun TestScope.failedReply(): ComposeViewModel {
        val viewModel = newViewModel()
        advanceUntilIdle()
        typeInto(viewModel.textField, "hi")
        return viewModel
    }

    @Test
    fun `a reply target that fails to load keeps the draft a reply and blocks sending`() =
        runTest(dispatcher) {
            val viewModel = failedReply()
            val state = viewModel.state.value
            assertEquals(SessionError.NotFound, state.replyFailure)
            assertTrue(state.isReply)
            assertFalse(state.canSend())
            viewModel.send()
            advanceUntilIdle()
            assertEquals(emptyList(), drafts)
        }

    @Test
    fun `retry loads the post and starts the reply`() =
        runTest(dispatcher) {
            val viewModel = failedReply()
            answerThread()
            viewModel.retryReply()
            assertTrue(viewModel.state.value.isLoadingReply)
            advanceUntilIdle()
            val state = viewModel.state.value
            assertEquals(target().id, state.replyTo?.id)
            assertNull(state.replyFailure)
            assertEquals(listOf("thread 7", "thread 7"), session.timelines.calls)
        }

    @Test
    fun `retry while the post loads does nothing`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<PostThread>>()
            session.timelines.thread = { answer.await() }
            val viewModel = newViewModel()
            advanceUntilIdle()
            viewModel.retryReply()
            advanceUntilIdle()
            assertEquals(listOf("thread 7"), session.timelines.calls)
        }

    @Test
    fun `continue makes the reply followers only and asks who may see it`() =
        runTest(dispatcher) {
            val viewModel = failedReply()
            viewModel.continueUnchecked()
            val state = viewModel.state.value
            assertNull(state.replyFailure)
            assertTrue(state.isReply)
            assertTrue(state.isReplyUnchecked)
            assertTrue(state.isReplyVisibilityAsked)
            assertEquals(Visibility.FollowersOnly, state.visibility)
        }

    @Test
    fun `keeping followers only sends a followers-only reply that names the post`() =
        runTest(dispatcher) {
            val viewModel = failedReply()
            viewModel.continueUnchecked()
            viewModel.keepFollowersOnly()
            assertFalse(viewModel.state.value.isReplyVisibilityAsked)
            viewModel.send()
            advanceUntilIdle()
            val reply = PostDraft(text = "hi", visibility = Visibility.FollowersOnly, replyToId = "7")
            assertEquals(listOf(reply), drafts)
        }

    @Test
    fun `making it public sends a public reply that still names the post`() =
        runTest(dispatcher) {
            val viewModel = failedReply()
            viewModel.continueUnchecked()
            viewModel.makeReplyPublic()
            assertFalse(viewModel.state.value.isReplyVisibilityAsked)
            assertTrue(viewModel.state.value.isReplyUnchecked)
            viewModel.send()
            advanceUntilIdle()
            assertEquals(listOf(PostDraft(text = "hi", visibility = Visibility.Public, replyToId = "7")), drafts)
        }

    @Test
    fun `discard asks the screen to close without sending`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            advanceUntilIdle()
            viewModel.continueUnchecked()
            viewModel.discardDraft()
            advanceUntilIdle()
            assertEquals(listOf<ComposeEvent>(ComposeEvent.Discarded), events)
            assertEquals(emptyList(), session.publishing.calls)
        }

    @Test
    fun `continue without a failure changes nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(replyToId = null)
            advanceUntilIdle()
            val before = viewModel.state.value
            viewModel.continueUnchecked()
            viewModel.retryReply()
            advanceUntilIdle()
            assertEquals(before, viewModel.state.value)
            assertEquals(emptyList(), session.timelines.calls)
        }

    @Test
    fun `retry from the dialog clears the warning and reloads`() =
        runTest(dispatcher) {
            val viewModel = failedReply()
            viewModel.continueUnchecked()
            answerThread()
            viewModel.retryReply()
            assertFalse(viewModel.state.value.isReplyUnchecked)
            assertFalse(viewModel.state.value.isReplyVisibilityAsked)
            advanceUntilIdle()
            val state = viewModel.state.value
            assertEquals(target().id, state.replyTo?.id)
            assertEquals(Visibility.FollowersOnly, state.visibility)
        }

    @Test
    fun `nothing can be sent while the post being answered loads`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<PostThread>>()
            session.timelines.thread = { answer.await() }
            val viewModel = newViewModel()
            advanceUntilIdle()
            typeInto(viewModel.textField, "hi")
            assertTrue(viewModel.state.value.isLoadingReply)
            assertFalse(viewModel.state.value.canSend())
            viewModel.send()
            advanceUntilIdle()
            assertEquals(emptyList(), session.publishing.calls)
        }
}
