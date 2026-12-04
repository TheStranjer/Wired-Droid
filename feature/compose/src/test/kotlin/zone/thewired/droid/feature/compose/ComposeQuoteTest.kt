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
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ComposeQuoteTest {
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

    private fun newViewModel(quoteId: String? = "q1") =
        ComposeViewModel(
            account = key.storageKey,
            replyToId = null,
            quoteId = quoteId,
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

    /** Lets every thread answer with [focus]. */
    private fun answerThread(focus: Post) {
        val thread = PostThread(ancestors = emptyList(), focus = focus, descendants = emptyList())
        session.timelines.thread = { Outcome.Success(thread) }
    }

    @Test
    fun `a quote loads the quoted post and leaves the text empty`() =
        runTest(dispatcher) {
            val quoted = target().copy(id = "q1")
            answerThread(quoted)
            val viewModel = newViewModel()
            advanceUntilIdle()
            assertEquals(quoted, viewModel.state.value.quoteOf)
            assertFalse(viewModel.state.value.isLoadingQuote)
            assertEquals("", viewModel.state.value.text)
            assertEquals(null, viewModel.state.value.replyTo)
        }

    @Test
    fun `sends the id of the quoted post with the draft`() =
        runTest(dispatcher) {
            answerThread(target().copy(id = "q1"))
            val viewModel = newViewModel()
            advanceUntilIdle()
            typeInto(viewModel.textField, "look at this")
            viewModel.send()
            advanceUntilIdle()
            assertEquals(
                listOf(PostDraft(text = "look at this", visibility = Visibility.Public, quoteId = "q1")),
                drafts,
            )
        }

    @Test
    fun `cannot send a quote before the quoted post is known`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<PostThread>>()
            session.timelines.thread = { answer.await() }
            val viewModel = newViewModel()
            runCurrent()
            typeInto(viewModel.textField, "hello")
            assertTrue(viewModel.state.value.isLoadingQuote)
            assertFalse(viewModel.state.value.canSend())
            viewModel.send()
            runCurrent()
            assertEquals(emptyList(), session.publishing.calls)
            answer.complete(Outcome.Success(PostThread(emptyList(), target().copy(id = "q1"), emptyList())))
            advanceUntilIdle()
            assertTrue(viewModel.state.value.canSend())
        }

    @Test
    fun `tells the reader when the quoted post cannot be loaded`() =
        runTest(dispatcher) {
            session.timelines.thread = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            advanceUntilIdle()
            assertEquals(listOf<ComposeEvent>(ComposeEvent.ShowError(SessionError.NotFound)), events)
            assertEquals(null, viewModel.state.value.quoteOf)
            assertFalse(viewModel.state.value.isLoadingQuote)
        }
}
