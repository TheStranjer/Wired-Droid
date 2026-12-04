package zone.thewired.droid.feature.compose

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostDraft
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.FakeMediaReader
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import zone.thewired.droid.feature.compose.ComposeTestDoubles.attachment
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ComposeDescriptionTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val reader = FakeMediaReader()
    private val drafts = mutableListOf<PostDraft>()
    private val described = mutableListOf<Pair<String, String>>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.publishing.upload = { media -> Outcome.Success(attachment("id-${media.fileName}")) }
        session.publishing.describeMedia = { id, text ->
            described += id to text
            Outcome.Success(attachment(id))
        }
        session.publishing.publish = { draft ->
            drafts += draft.copy(idempotencyKey = null)
            Outcome.Success(SampleData.post("99"))
        }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.newViewModel(): ComposeViewModel {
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
                        reader = reader,
                    ),
                savedState = SavedStateHandle(),
            )
        advanceUntilIdle()
        return viewModel
    }

    /** A composer with the files [names] uploaded, none of them described. */
    private fun TestScope.withUploaded(vararg names: String): ComposeViewModel {
        val viewModel = newViewModel()
        viewModel.addMedia(names.map { "content://m/$it" })
        advanceUntilIdle()
        return viewModel
    }

    private fun ComposeViewModel.attachments(): List<AttachmentState> = state.value.attachments

    private fun ComposeViewModel.describe(
        index: Int,
        text: String,
    ) {
        setDescription(attachments()[index].localId, text)
    }

    @Test
    fun `a changed description is sent before the post`() =
        runTest(dispatcher) {
            val viewModel = withUploaded("a.png")
            viewModel.describe(0, "a cat")
            typeInto(viewModel.textField, "look")
            viewModel.send()
            advanceUntilIdle()
            val calls = session.publishing.calls
            val describe = calls.indexOf("describeMedia id-a.png a cat")
            val publish = calls.indexOfFirst { it.startsWith("publish ") }
            assertTrue(describe >= 0)
            assertTrue(describe < publish)
            assertEquals("a cat", viewModel.attachments().single().sentDescription)
            assertEquals(listOf(listOf("id-a.png")), drafts.map { it.mediaIds })
        }

    @Test
    fun `an unchanged description is not sent again`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.addMedia(listOf("content://m/a.png"))
            viewModel.describe(0, "a cat")
            advanceUntilIdle()
            viewModel.send()
            advanceUntilIdle()
            assertEquals(emptyList(), described)
            assertEquals(1, drafts.size)
        }

    @Test
    fun `a description typed while the file uploads is sent on send`() =
        runTest(dispatcher) {
            val release = CompletableDeferred<Unit>()
            session.publishing.upload = { media ->
                release.await()
                Outcome.Success(attachment("id-${media.fileName}"))
            }
            val viewModel = withUploaded("a.png")
            viewModel.describe(0, "typed during the upload")
            release.complete(Unit)
            advanceUntilIdle()
            viewModel.send()
            advanceUntilIdle()
            assertEquals(listOf("id-a.png" to "typed during the upload"), described)
            assertEquals(1, drafts.size)
        }

    @Test
    fun `a failed description stops the send`() =
        runTest(dispatcher) {
            val failure = SessionError.Server(422, "Description too long")
            session.publishing.describeMedia = { _, _ -> Outcome.Failure(failure) }
            val viewModel = withUploaded("a.png")
            viewModel.describe(0, "a cat")
            viewModel.send()
            advanceUntilIdle()
            assertEquals(emptyList(), drafts)
            assertEquals(failure, viewModel.state.value.sendFailure)
            assertFalse(viewModel.state.value.isSending)
            assertEquals("", viewModel.attachments().single().sentDescription)
        }

    @Test
    fun `the first failure stops the other descriptions`() =
        runTest(dispatcher) {
            session.publishing.describeMedia = { id, text ->
                described += id to text
                Outcome.Failure(SessionError.NotFound)
            }
            val viewModel = withUploaded("a.png", "b.png")
            viewModel.describe(0, "a cat")
            viewModel.describe(1, "a dog")
            viewModel.send()
            advanceUntilIdle()
            assertEquals(listOf("id-a.png" to "a cat"), described)
            assertEquals(emptyList(), drafts)
        }

    @Test
    fun `without a session the description fails as unauthorized`() =
        runTest(dispatcher) {
            // The view model looks its session up only once, so the uploads are driven directly.
            var lookups = 0
            val state = MutableStateFlow(ComposeUiState())
            val uploads =
                MediaUploads(
                    scope = this,
                    state = state,
                    reader = reader,
                    session = { session.takeIf { lookups++ == 0 } },
                    log = diagnostics.log,
                )
            uploads.add(listOf("content://m/a.png"))
            advanceUntilIdle()
            state.value =
                state.value.withDescription(
                    state.value.attachments
                        .single()
                        .localId,
                    "a cat",
                )
            assertEquals(SessionError.Unauthorized, uploads.sendDescriptions())
            assertEquals(emptyList(), described)
        }

    @Test
    fun `what is typed while a description is on its way is sent too`() =
        runTest(dispatcher) {
            val viewModel = withUploaded("a.png")
            session.publishing.describeMedia = { id, text ->
                described += id to text
                if (described.size == 1) viewModel.describe(0, "a black cat")
                Outcome.Success(attachment(id))
            }
            viewModel.describe(0, "a cat")
            viewModel.send()
            advanceUntilIdle()
            assertEquals(listOf("id-a.png" to "a cat", "id-a.png" to "a black cat"), described)
            assertEquals(1, drafts.size)
        }

    @Test
    fun `a file added while a description is on its way goes with the post`() =
        runTest(dispatcher) {
            val viewModel = withUploaded("a.png")
            session.publishing.describeMedia = { id, _ ->
                viewModel.addMedia(listOf("content://m/b.png"))
                Outcome.Success(attachment(id))
            }
            viewModel.describe(0, "a cat")
            viewModel.send()
            advanceUntilIdle()
            assertEquals(listOf(listOf("id-a.png", "id-b.png")), drafts.map { it.mediaIds })
        }
}
