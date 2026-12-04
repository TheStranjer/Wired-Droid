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
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostDraft
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Writing in Markdown or plain text, through the view model. */
@OptIn(ExperimentalCoroutinesApi::class)
class ComposeMarkdownTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val drafts = mutableListOf<PostDraft>()
    private val formatting = setOf(Capability.MarkdownPosts)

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

    /** A view model writing a new post on a server with [features], once everything has loaded. */
    private fun TestScope.composing(features: Set<Capability> = formatting): ComposeViewModel {
        val viewModel =
            ComposeViewModel(
                account = key.storageKey,
                replyToId = null,
                quoteId = null,
                dependencies =
                    ComposeTestDoubles.dependencies(
                        sessions = { session },
                        accounts = ComposeTestDoubles.FakeAccountRepository(listOf(account(features = features))),
                        log = diagnostics.log,
                    ),
                savedState = SavedStateHandle(),
            )
        advanceUntilIdle()
        return viewModel
    }

    /** Types a post with Markdown in it into [viewModel] and sends it. */
    private fun TestScope.sendMarked(viewModel: ComposeViewModel) {
        typeInto(viewModel.textField, "**hi**")
        viewModel.send()
        advanceUntilIdle()
    }

    @Test
    fun `offers markdown, on, where the server formats it`() =
        runTest(dispatcher) {
            val without = composing(features = emptySet())
            val with = composing()
            assertFalse(without.state.value.isMarkdownAvailable)
            assertTrue(with.state.value.isMarkdownAvailable)
            assertTrue(with.state.value.isMarkdown)
        }

    @Test
    fun `sends markdown where the server formats it`() =
        runTest(dispatcher) {
            sendMarked(composing())
            assertTrue(drafts.single().isMarkdown)
        }

    @Test
    fun `sends plain text once markdown is switched off`() =
        runTest(dispatcher) {
            val viewModel = composing()
            viewModel.toggleMarkdown()
            sendMarked(viewModel)
            assertFalse(drafts.single().isMarkdown)
            viewModel.toggleMarkdown()
            assertTrue(viewModel.state.value.isMarkdown)
        }

    @Test
    fun `never marks a draft as markdown where the server cannot format it`() =
        runTest(dispatcher) {
            sendMarked(composing(features = emptySet()))
            assertFalse(drafts.single().isMarkdown)
        }
}
