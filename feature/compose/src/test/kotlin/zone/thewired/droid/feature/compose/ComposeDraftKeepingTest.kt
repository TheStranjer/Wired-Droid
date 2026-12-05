package zone.thewired.droid.feature.compose

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.datastore.StoredDraft
import zone.thewired.droid.core.datastore.StoredDraftPoll
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.FakeDraftStore
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import zone.thewired.droid.feature.compose.ComposeTestDoubles.target
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Keeping, restoring and deleting the draft, through the view model. */
@OptIn(ExperimentalCoroutinesApi::class)
class ComposeDraftKeepingTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val store = FakeDraftStore()
    private val sentKeys = mutableListOf<String?>()
    private val lain = Handle("lain", "wired.example")
    private val addressing = account(features = setOf(Capability.ExplicitAddressing))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.publishing.publish = { draft ->
            sentKeys += draft.idempotencyKey
            Outcome.Success(SampleData.post("99"))
        }
        answerThread()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun answerThread(spoilerText: String = "") {
        val focus = target(mentions = listOf(Handle("alice", "a.example")), spoilerText = spoilerText)
        session.timelines.thread = { Outcome.Success(PostThread(emptyList(), focus, emptyList())) }
    }

    private fun newViewModel(
        replyToId: String? = null,
        quoteId: String? = null,
        savedState: SavedStateHandle = SavedStateHandle(),
        stored: StoredAccount = account(),
    ) = ComposeViewModel(
        account = key.storageKey,
        start = ComposeStart(replyToId = replyToId, quoteId = quoteId),
        dependencies =
            ComposeTestDoubles.dependencies(
                sessions = { session },
                accounts = ComposeTestDoubles.FakeAccountRepository(listOf(stored)),
                log = diagnostics.log,
                drafts = store,
            ),
        savedState = savedState,
    )

    private fun draft(
        context: String = "new",
        text: String = "kept words",
        visibility: Visibility = Visibility.Public,
        addressed: List<String> = emptyList(),
    ) = StoredDraft(
        context = context,
        text = text,
        spoilerText = "",
        isSpoilerShown = false,
        visibility = visibility,
        isSensitive = false,
        isMarkdown = true,
        media = emptyList(),
        poll = null,
        addressed = addressed,
        idempotencyKey = "kept-key",
        scheduledAt = null,
        language = null,
        savedAt = Instant.fromEpochMilliseconds(500),
    )

    private fun keep(draft: StoredDraft) {
        store.kept.value = mapOf(key.storageKey to listOf(draft))
    }

    private fun kept(): List<StoredDraft> = store.kept.value[key.storageKey].orEmpty()

    /**
     * A view model once everything has loaded, with the calls made so far forgotten. Its fields have noticed
     * what the composer wrote into them, as in a running app, so an edit back to empty is seen as one.
     */
    private fun TestScope.loaded(replyToId: String? = null): ComposeViewModel {
        val viewModel = newViewModel(replyToId = replyToId)
        advanceUntilIdle()
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()
        store.calls.clear()
        return viewModel
    }

    @Test
    fun `closing keeps what was typed under the new-post context`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            typeInto(viewModel.textField, "hi")
            viewModel.saveDraft()
            val saved = kept().single()
            assertEquals("new", saved.context)
            assertEquals("hi", saved.text)
            assertEquals(Instant.fromEpochMilliseconds(1_000), saved.savedAt)
        }

    @Test
    fun `offers no drafts list unless given a way to open it`() =
        runTest(dispatcher) {
            val actions = loaded().toActions(onClose = {}, onAddMedia = {})
            assertNull(actions.onOpenDrafts)
        }

    @Test
    fun `typing saves the draft two seconds after the last change`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            typeInto(viewModel.textField, "hi")
            advanceTimeBy(1.9.seconds)
            assertEquals(emptyList(), store.calls)
            advanceTimeBy(0.2.seconds)
            assertEquals(listOf("save new"), store.calls)
        }

    @Test
    fun `reopening the same context restores the draft`() =
        runTest(dispatcher) {
            keep(
                draft(visibility = Visibility.Unlisted).copy(
                    spoilerText = "food",
                    isSpoilerShown = true,
                    isSensitive = true,
                    poll = StoredDraftPoll(listOf("yes", "no"), 600, isMultipleChoice = true),
                ),
            )
            val viewModel = newViewModel()
            advanceUntilIdle()
            val state = viewModel.state.value
            assertEquals("kept words", viewModel.textField.text.toString())
            assertEquals("food", viewModel.spoilerField.text.toString())
            assertEquals("kept words", state.text)
            assertEquals("food", state.spoilerText)
            assertTrue(state.isSpoilerShown)
            assertTrue(state.isSensitive)
            assertTrue(viewModel.isDraftRestored)
            assertEquals(Visibility.Unlisted, state.visibility)
            assertEquals(PollEditorState(listOf("yes", "no"), 600, isMultipleChoice = true), state.poll)
        }

    @Test
    fun `a reply restores its own draft and keeps the reader's recipients`() =
        runTest(dispatcher) {
            keep(draft(context = "reply:7", addressed = listOf("@lain@wired.example")))
            val viewModel = newViewModel(replyToId = "7", stored = addressing)
            advanceUntilIdle()
            assertEquals(listOf(lain), viewModel.state.value.addressed)
            assertEquals("kept words", viewModel.state.value.text)
        }

    @Test
    fun `a retried reply target is addressed to the kept recipients too`() =
        runTest(dispatcher) {
            keep(draft(context = "reply:7", addressed = listOf("@lain@wired.example")))
            session.timelines.thread = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel(replyToId = "7", stored = addressing)
            advanceUntilIdle()
            answerThread()
            viewModel.retryReply()
            advanceUntilIdle()
            assertEquals(listOf(lain), viewModel.state.value.addressed)
        }

    @Test
    fun `restored text and warning are not replaced by those of the reply target`() =
        runTest(dispatcher) {
            keep(draft(context = "reply:7").copy(spoilerText = "mine", isSpoilerShown = true))
            answerThread(spoilerText = "food")
            val viewModel = newViewModel(replyToId = "7")
            advanceUntilIdle()
            assertEquals("kept words", viewModel.textField.text.toString())
            assertEquals("kept words", viewModel.state.value.text)
            assertEquals("mine", viewModel.spoilerField.text.toString())
            assertEquals("mine", viewModel.state.value.spoilerText)
        }

    @Test
    fun `a quote and a new post keep separate drafts`() =
        runTest(dispatcher) {
            val quote = newViewModel(quoteId = "q1")
            val fresh = newViewModel()
            advanceUntilIdle()
            typeInto(quote.textField, "about that")
            typeInto(fresh.textField, "fresh")
            quote.saveDraft()
            fresh.saveDraft()
            assertEquals(
                mapOf("quote:q1" to "about that", "new" to "fresh"),
                kept().associate { it.context to it.text },
            )
        }

    @Test
    fun `a restored visibility the server does not offer is ignored`() =
        runTest(dispatcher) {
            keep(draft(visibility = Visibility.LocalOnly))
            val viewModel = newViewModel()
            advanceUntilIdle()
            assertEquals(Visibility.Public, viewModel.state.value.visibility)
        }

    @Test
    fun `a draft with only the prefilled mention is not kept`() =
        runTest(dispatcher) {
            val viewModel = loaded(replyToId = "7")
            viewModel.saveDraft()
            assertEquals(listOf("delete reply:7"), store.calls)
        }

    @Test
    fun `an emptied draft deletes the kept one`() =
        runTest(dispatcher) {
            keep(draft())
            val viewModel = loaded()
            typeInto(viewModel.textField, "")
            viewModel.saveDraft()
            assertEquals(emptyList(), kept())
        }

    @Test
    fun `a sent draft is deleted and not saved again`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            typeInto(viewModel.textField, "hi")
            viewModel.saveDraft()
            viewModel.send()
            advanceUntilIdle()
            viewModel.saveDraft()
            assertEquals(listOf("save new", "delete new"), store.calls)
            assertEquals(emptyList(), kept())
        }

    @Test
    fun `a failed send keeps the draft`() =
        runTest(dispatcher) {
            session.publishing.publish = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = loaded()
            typeInto(viewModel.textField, "hi")
            viewModel.send()
            advanceUntilIdle()
            assertEquals(listOf("hi"), kept().map { it.text })
        }

    @Test
    fun `discarding deletes the draft and closes`() =
        runTest(dispatcher) {
            val viewModel = loaded(replyToId = "7")
            val events = mutableListOf<ComposeEvent>()
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler),
            ) { viewModel.events.collect { events += it } }
            runCurrent()
            viewModel.discardDraft()
            advanceUntilIdle()
            assertEquals(listOf("delete reply:7"), store.calls)
            assertEquals(listOf<ComposeEvent>(ComposeEvent.Discarded), events)
        }

    @Test
    fun `the restored idempotency key is sent`() =
        runTest(dispatcher) {
            keep(draft())
            val viewModel = newViewModel()
            advanceUntilIdle()
            viewModel.send()
            advanceUntilIdle()
            assertEquals(listOf<String?>("kept-key"), sentKeys)
        }

    @Test
    fun `nothing is saved before the kept draft was looked up`() =
        runTest(dispatcher) {
            val lookup = CompletableDeferred<Unit>()
            store.gate = lookup
            val viewModel = newViewModel()
            advanceUntilIdle()
            viewModel.saveDraft()
            assertEquals(emptyList(), store.calls)
            lookup.complete(Unit)
            advanceUntilIdle()
        }

    @Test
    fun `text from the saved state wins over the kept draft`() =
        runTest(dispatcher) {
            keep(draft(text = "older"))
            val savedState = SavedStateHandle(mapOf("text" to "newer"))
            val viewModel = newViewModel(savedState = savedState)
            advanceUntilIdle()
            assertEquals("newer", viewModel.textField.text.toString())
            assertEquals("newer", viewModel.state.value.text)
            typeInto(viewModel.textField, "newest")
            assertEquals("newest", savedState.get<String>("text"))
        }

    @Test
    fun `a warning from the saved state wins over the kept draft`() =
        runTest(dispatcher) {
            keep(draft().copy(spoilerText = "older"))
            val savedState = SavedStateHandle(mapOf("spoiler" to "newer"))
            val viewModel = newViewModel(savedState = savedState)
            advanceUntilIdle()
            assertEquals("newer", viewModel.spoilerField.text.toString())
            assertEquals("kept words", viewModel.textField.text.toString())
            typeInto(viewModel.spoilerField, "newest")
            assertEquals("newest", savedState.get<String>("spoiler"))
        }
}
