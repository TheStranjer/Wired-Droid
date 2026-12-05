package zone.thewired.droid.feature.compose

import androidx.lifecycle.SavedStateHandle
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
import zone.thewired.droid.core.datastore.StoredDraft
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostEdit
import zone.thewired.droid.core.protocol.session.PostSource
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import zone.thewired.droid.feature.compose.ComposeTestDoubles.attachment
import zone.thewired.droid.feature.compose.ComposeTestDoubles.target
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Editing a published post: loading it with its source, and putting the new version. */
@OptIn(ExperimentalCoroutinesApi::class)
class ComposeEditTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val drafts = ComposeTestDoubles.FakeDraftStore()
    private val store = ComposeTestDoubles.testPostStore(SessionProvider { session })

    private val post =
        target(visibility = Visibility.Unlisted).copy(
            isSensitive = true,
            media = listOf(attachment("m1").copy(description = "cat")),
        )
    private val answer = post.copy(content = "<p>hello!</p>")

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        val thread = PostThread(ancestors = emptyList(), focus = post, descendants = emptyList())
        session.timelines.thread = { Outcome.Success(thread) }
        session.publishing.source = { Outcome.Success(PostSource(text = "hello", spoilerText = "cw")) }
        session.publishing.edit = { _, _ -> Outcome.Success(answer) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel() =
        ComposeViewModel(
            account = key.storageKey,
            start = ComposeStart(editId = post.id),
            dependencies =
                ComposeTestDoubles.dependencies(
                    sessions = SessionProvider { session },
                    accounts = ComposeTestDoubles.FakeAccountRepository(listOf(account())),
                    log = diagnostics.log,
                    drafts = drafts,
                    posts = store,
                ),
            savedState = SavedStateHandle(),
        )

    private fun TestScope.loaded(): ComposeViewModel {
        val viewModel = newViewModel()
        advanceUntilIdle()
        return viewModel
    }

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: ComposeViewModel): List<ComposeEvent> {
        val events = mutableListOf<ComposeEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    private fun TestScope.sendAndSettle(viewModel: ComposeViewModel) {
        viewModel.send()
        advanceUntilIdle()
    }

    private fun sentEdits(): List<String> = session.publishing.calls.filter { it.startsWith("edit ") }

    private fun expected(
        text: String = "hello",
        spoilerText: String = "cw",
        mediaDescriptions: Map<String, String> = emptyMap(),
    ): String {
        val edit =
            PostEdit(
                text = text,
                spoilerText = spoilerText,
                isSensitive = true,
                mediaIds = listOf("m1"),
                mediaDescriptions = mediaDescriptions,
            )
        return "edit ${post.id} $edit"
    }

    private fun stored() = store.overrides(key).value[post.id]

    @Test
    fun `loads the post and its source for editing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            val state = viewModel.state.value
            assertEquals(post, state.editing)
            assertFalse(state.isLoadingEdit)
            assertEquals("hello", viewModel.textField.text.toString())
            assertEquals("cw", viewModel.spoilerField.text.toString())
            assertTrue(state.isSpoilerShown)
            assertTrue(state.isSensitive)
            assertEquals(Visibility.Unlisted, state.visibility)
            assertEquals(listOf(Visibility.Unlisted), state.availableVisibilities)
            val file = state.attachments.single()
            assertEquals(AttachmentStatus.Uploaded("m1"), file.status)
            assertEquals("cat", file.description)
            assertEquals("cat", file.sentDescription)
            assertFalse(state.isPollAllowed)
        }

    @Test
    fun `an edit neither restores nor touches the kept new post`() =
        runTest(dispatcher) {
            val kept =
                StoredDraft(
                    context = "new",
                    text = "unrelated",
                    spoilerText = "",
                    isSpoilerShown = false,
                    visibility = Visibility.Public,
                    isSensitive = false,
                    isMarkdown = true,
                    media = emptyList(),
                    poll = null,
                    addressed = emptyList(),
                    idempotencyKey = "kept-key",
                    scheduledAt = null,
                    language = null,
                    savedAt = Instant.fromEpochMilliseconds(500),
                )
            drafts.kept.value = mapOf(key.storageKey to listOf(kept))
            val viewModel = loaded()
            viewModel.saveDraft()
            sendAndSettle(viewModel)
            assertEquals("hello", viewModel.textField.text.toString())
            assertEquals(emptyList(), drafts.calls)
        }

    @Test
    fun `a failed source says so and leaves the draft empty`() =
        runTest(dispatcher) {
            session.publishing.source = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            advanceUntilIdle()
            assertEquals(listOf<ComposeEvent>(ComposeEvent.ShowError(SessionError.NotFound)), events)
            assertFalse(viewModel.state.value.isLoadingEdit)
            assertNull(viewModel.state.value.editing)
            assertEquals("", viewModel.textField.text.toString())
        }

    @Test
    fun `a post that did not load cannot be sent as a new one`() =
        runTest(dispatcher) {
            session.timelines.thread = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = loaded()
            typeInto(viewModel.textField, "hello")
            assertFalse(viewModel.state.value.canSend())
            sendAndSettle(viewModel)
            assertTrue(session.publishing.calls.isEmpty())
        }

    @Test
    fun `sends the edit with changed descriptions and stores the answer`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            val events = collectEvents(viewModel)
            val file =
                viewModel.state.value.attachments
                    .single()
            viewModel.setDescription(file.localId, "a cat")
            typeInto(viewModel.textField, "hello!")
            sendAndSettle(viewModel)
            assertEquals(listOf(expected(text = "hello!", mediaDescriptions = mapOf("m1" to "a cat"))), sentEdits())
            assertTrue(session.publishing.calls.none { it.startsWith("describeMedia") || it.startsWith("publish") })
            assertEquals(answer, stored())
            assertEquals(listOf<ComposeEvent>(ComposeEvent.Edited(answer)), events)
            assertFalse(viewModel.state.value.isSending)
        }

    @Test
    fun `an unchanged description is not sent`() =
        runTest(dispatcher) {
            sendAndSettle(loaded())
            assertEquals(listOf(expected()), sentEdits())
        }

    @Test
    fun `a removed warning is sent empty`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            viewModel.toggleSpoiler()
            sendAndSettle(viewModel)
            assertEquals(listOf(expected(spoilerText = "")), sentEdits())
        }

    @Test
    fun `a failed edit keeps the draft`() =
        runTest(dispatcher) {
            session.publishing.edit = { _, _ -> Outcome.Failure(SessionError.Unauthorized) }
            val viewModel = loaded()
            val events = collectEvents(viewModel)
            val before = viewModel.state.value
            sendAndSettle(viewModel)
            assertEquals(before.copy(sendFailure = SessionError.Unauthorized), viewModel.state.value)
            assertNull(stored())
            assertEquals(emptyList(), events)
        }

    @Test
    fun `a newly added file joins the edit`() =
        runTest(dispatcher) {
            session.publishing.upload = { Outcome.Success(attachment("m2")) }
            val viewModel = loaded()
            viewModel.addMedia(listOf("content://m/a.png"))
            advanceUntilIdle()
            sendAndSettle(viewModel)
            val edit = PostEdit(text = "hello", spoilerText = "cw", isSensitive = true, mediaIds = listOf("m1", "m2"))
            assertEquals(listOf("edit ${post.id} $edit"), sentEdits())
        }

    @Test
    fun `can't send while the post loads`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertTrue(viewModel.state.value.isLoadingEdit)
            assertFalse(
                viewModel.state.value
                    .copy(text = "early")
                    .canSend(),
            )
            advanceUntilIdle()
            assertTrue(viewModel.state.value.canSend())
        }
}
