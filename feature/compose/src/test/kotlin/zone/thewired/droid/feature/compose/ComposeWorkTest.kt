package zone.thewired.droid.feature.compose

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the composer says it has going on. */
@OptIn(ExperimentalCoroutinesApi::class)
class ComposeWorkTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val reader = ComposeTestDoubles.FakeMediaReader()

    /** Each report so far: whether the draft was unsent, then whether it was on its way. */
    private val reports = mutableListOf<Pair<Boolean, Boolean>>()

    private val clean = false to false
    private val unsent = true to false

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A composer that began as [start] says and reports into [reports]. */
    private fun TestScope.composer(start: ComposeStart = ComposeStart()): ComposeViewModel {
        val viewModel =
            ComposeViewModel(
                account = key.storageKey,
                start = start,
                dependencies =
                    ComposeTestDoubles.dependencies(
                        sessions = SessionProvider { session },
                        accounts = ComposeTestDoubles.FakeAccountRepository(listOf(account(setOf(Capability.Polls)))),
                        log = diagnostics.log,
                        reader = reader,
                    ),
                savedState = SavedStateHandle(),
            )
        advanceUntilIdle()
        viewModel.reportWork { hasUnsentText, isSending -> reports += hasUnsentText to isSending }
        runCurrent()
        return viewModel
    }

    @Test
    fun `typed text is unsent and blank text is not`() =
        runTest(dispatcher) {
            val viewModel = composer()
            assertEquals(clean, reports.last())
            typeInto(viewModel.textField, "hello")
            assertEquals(unsent, reports.last())
            typeInto(viewModel.textField, "  ")
            assertEquals(clean, reports.last())
        }

    @Test
    fun `a content warning or a poll is unsent`() =
        runTest(dispatcher) {
            val viewModel = composer()
            typeInto(viewModel.spoilerField, "spoilers")
            assertEquals(unsent, reports.last())
            typeInto(viewModel.spoilerField, "")
            viewModel.addPoll()
            runCurrent()
            assertEquals(unsent, reports.last())
        }

    @Test
    fun `a prefilled mention alone is not unsent`() =
        runTest(dispatcher) {
            val _ = composer(ComposeStart(mention = "@lain@wired.example"))
            assertEquals(clean, reports.last())
        }

    @Test
    fun `a reply's own mentions and warning are not unsent until changed`() =
        runTest(dispatcher) {
            val target = ComposeTestDoubles.target(spoilerText = "cw")
            session.timelines.thread = {
                Outcome.Success(PostThread(ancestors = emptyList(), focus = target, descendants = emptyList()))
            }
            val viewModel = composer(ComposeStart(replyToId = target.id))
            assertEquals(clean, reports.last())
            typeInto(viewModel.spoilerField, "another warning")
            assertEquals(unsent, reports.last())
        }

    @Test
    fun `a send is in flight until it succeeds, which leaves nothing unsent`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<Post>>()
            session.publishing.publish = { answer.await() }
            val viewModel = composer()
            typeInto(viewModel.textField, "hello")
            viewModel.send()
            advanceUntilIdle()
            assertEquals(true to true, reports.last())
            answer.complete(Outcome.Success(SampleData.post("99")))
            advanceUntilIdle()
            assertEquals(clean, reports.last())
        }

    @Test
    fun `a file being uploaded is in flight`() =
        runTest(dispatcher) {
            reader.gate = CompletableDeferred()
            val viewModel = composer()
            viewModel.addMedia(listOf("content://pictures/a.png"))
            runCurrent()
            assertEquals(true to true, reports.last())
        }

    @Test
    fun `a new asker replaces the one before`() =
        runTest(dispatcher) {
            val viewModel = composer()
            val later = mutableListOf<Boolean>()
            viewModel.reportWork { hasUnsentText, _ -> later += hasUnsentText }
            runCurrent()
            typeInto(viewModel.textField, "hello")
            assertEquals(listOf(clean), reports)
            assertEquals(listOf(false, true), later)
        }
}
