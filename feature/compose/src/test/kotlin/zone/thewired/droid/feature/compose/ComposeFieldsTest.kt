package zone.thewired.droid.feature.compose

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.model.Post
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

@OptIn(ExperimentalCoroutinesApi::class)
class ComposeFieldsTest {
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

    private fun newViewModel(replyToId: String? = null) =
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

    /** Lets the thread of the post `7` answer with [focus]. */
    private fun answerThread(focus: Post) {
        val thread = PostThread(ancestors = emptyList(), focus = focus, descendants = emptyList())
        session.timelines.thread = { Outcome.Success(thread) }
    }

    @Test
    fun `the remaining count follows the fields`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            advanceUntilIdle()
            typeInto(viewModel.textField, "hello")
            assertEquals("hello", viewModel.state.value.text)
            assertEquals(495, viewModel.state.value.remaining)
            typeInto(viewModel.spoilerField, "cw")
            assertEquals("cw", viewModel.state.value.spoilerText)
            viewModel.toggleSpoiler()
            assertEquals(493, viewModel.state.value.remaining)
            typeInto(viewModel.textField, "")
            assertEquals(498, viewModel.state.value.remaining)
        }

    @Test
    fun `a reply fills the empty text field with the handles`() =
        runTest(dispatcher) {
            answerThread(target())
            val viewModel = newViewModel(replyToId = "7")
            advanceUntilIdle()
            assertEquals("@lain@wired.example ", viewModel.textField.text.toString())
            assertEquals("@lain@wired.example ", viewModel.state.value.text)
            assertEquals("", viewModel.spoilerField.text.toString())
        }

    @Test
    fun `a reply leaves text typed before it arrived alone`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<PostThread>>()
            session.timelines.thread = { answer.await() }
            val viewModel = newViewModel(replyToId = "7")
            advanceUntilIdle()
            typeInto(viewModel.textField, "typed first")
            answer.complete(Outcome.Success(PostThread(emptyList(), target(), emptyList())))
            advanceUntilIdle()
            assertEquals("typed first", viewModel.textField.text.toString())
            assertEquals("typed first", viewModel.state.value.text)
        }

    @Test
    fun `a reply fills the empty warning field with the warning of the post`() =
        runTest(dispatcher) {
            answerThread(target(spoilerText = "food"))
            val viewModel = newViewModel(replyToId = "7")
            advanceUntilIdle()
            assertEquals("food", viewModel.spoilerField.text.toString())
            assertEquals("food", viewModel.state.value.spoilerText)
        }

    @Test
    fun `a reply leaves a warning typed before it arrived alone`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<PostThread>>()
            session.timelines.thread = { answer.await() }
            val viewModel = newViewModel(replyToId = "7")
            advanceUntilIdle()
            typeInto(viewModel.spoilerField, "mine")
            answer.complete(Outcome.Success(PostThread(emptyList(), target(spoilerText = "food"), emptyList())))
            advanceUntilIdle()
            assertEquals("mine", viewModel.spoilerField.text.toString())
        }

    @Test
    fun `sending uses the text of the field`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            advanceUntilIdle()
            typeInto(viewModel.textField, "droidprobe fast typing test 1234567890")
            viewModel.send()
            advanceUntilIdle()
            assertEquals(listOf("droidprobe fast typing test 1234567890"), drafts.map { it.text })
        }
}
