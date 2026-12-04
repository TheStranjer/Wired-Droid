package zone.thewired.droid.feature.compose

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.model.MediaAttachment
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class ComposeMediaProcessingTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val reader = FakeMediaReader()
    private val drafts = mutableListOf<PostDraft>()

    /** What the server answers to the next checks of a file, in order; once used up, it is processed. */
    private val checks = ArrayDeque<Outcome<MediaAttachment>>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.publishing.upload = { media -> Outcome.Success(processing("id-${media.fileName}")) }
        session.publishing.media = { id -> checks.removeFirstOrNull() ?: Outcome.Success(attachment(id)) }
        session.publishing.publish = { draft ->
            drafts += draft.copy(idempotencyKey = null)
            Outcome.Success(SampleData.post("99"))
        }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun processing(id: String): MediaAttachment = attachment(id).copy(url = "")

    private fun alwaysProcessing() {
        session.publishing.media = { id -> Outcome.Success(processing(id)) }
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

    /** A composer with one file, `a.png`, uploaded and not yet checked. */
    private fun TestScope.withProcessingFile(): ComposeViewModel {
        val viewModel = newViewModel()
        viewModel.addMedia(listOf("content://m/a.png"))
        runCurrent()
        return viewModel
    }

    private fun ComposeViewModel.statuses(): List<AttachmentStatus> = state.value.attachments.map { it.status }

    private fun checkCalls(): Int = session.publishing.calls.count { it.startsWith("media ") }

    @Test
    fun `an upload without a url is processing until the server has it`() =
        runTest(dispatcher) {
            checks += Outcome.Success(processing("id-a.png"))
            checks += Outcome.Success(processing("id-a.png"))
            val viewModel = withProcessingFile()
            val processing = listOf<AttachmentStatus>(AttachmentStatus.Processing("id-a.png"))
            assertEquals(processing, viewModel.statuses())
            advanceTimeBy(1.seconds)
            runCurrent()
            assertEquals(processing, viewModel.statuses())
            assertEquals(1, checkCalls())
            advanceUntilIdle()
            assertEquals(listOf<AttachmentStatus>(AttachmentStatus.Uploaded("id-a.png")), viewModel.statuses())
            assertEquals(3, checkCalls())
        }

    @Test
    fun `the waits grow to eight seconds`() =
        runTest(dispatcher) {
            val times = mutableListOf<Long>()
            session.publishing.media = { id ->
                times += testScheduler.currentTime
                Outcome.Success(processing(id))
            }
            val viewModel = newViewModel()
            val start = currentTime
            viewModel.addMedia(listOf("content://m/a.png"))
            advanceTimeBy(23.seconds)
            runCurrent()
            assertEquals(listOf(1_000L, 3_000L, 7_000L, 15_000L, 23_000L), times.map { it - start })
        }

    @Test
    fun `a file still processing after ten minutes fails`() =
        runTest(dispatcher) {
            alwaysProcessing()
            val viewModel = withProcessingFile()
            advanceUntilIdle()
            val failed = AttachmentStatus.Failed(SessionError.Network("still processing"))
            assertEquals(listOf<AttachmentStatus>(failed), viewModel.statuses())
        }

    @Test
    fun `a network failure keeps waiting and another failure ends it`() =
        runTest(dispatcher) {
            checks += Outcome.Failure(SessionError.Network("timeout"))
            checks += Outcome.Failure(SessionError.NotFound)
            val viewModel = withProcessingFile()
            advanceUntilIdle()
            assertEquals(listOf<AttachmentStatus>(AttachmentStatus.Failed(SessionError.NotFound)), viewModel.statuses())
            assertEquals(2, checkCalls())
        }

    @Test
    fun `a file removed while processing stops the checks`() =
        runTest(dispatcher) {
            alwaysProcessing()
            val viewModel = withProcessingFile()
            advanceTimeBy(1.seconds)
            runCurrent()
            assertEquals(1, checkCalls())
            viewModel.removeMedia(
                viewModel.state.value.attachments
                    .single()
                    .localId,
            )
            advanceUntilIdle()
            assertEquals(emptyList(), viewModel.statuses())
            assertEquals(1, checkCalls())
        }

    @Test
    fun `a send waits for processing and then posts the file`() =
        runTest(dispatcher) {
            val viewModel = withProcessingFile()
            viewModel.send()
            runCurrent()
            assertTrue(viewModel.state.value.isSending)
            assertEquals(emptyList(), drafts)
            advanceUntilIdle()
            assertEquals(listOf(listOf("id-a.png")), drafts.map { it.mediaIds })
            assertFalse(viewModel.state.value.isSending)
        }

    @Test
    fun `a file added while a send waits goes with the post`() =
        runTest(dispatcher) {
            val viewModel = withProcessingFile()
            viewModel.send()
            val release = CompletableDeferred<Unit>()
            session.publishing.upload = { media ->
                release.await()
                Outcome.Success(attachment("id-${media.fileName}"))
            }
            viewModel.addMedia(listOf("content://m/b.png"))
            advanceUntilIdle()
            assertEquals(emptyList(), drafts)
            release.complete(Unit)
            advanceUntilIdle()
            assertEquals(listOf(listOf("id-a.png", "id-b.png")), drafts.map { it.mediaIds })
        }

    @Test
    fun `a send stops when a file fails while it waits`() =
        runTest(dispatcher) {
            checks += Outcome.Failure(SessionError.NotFound)
            val viewModel = withProcessingFile()
            viewModel.send()
            advanceUntilIdle()
            assertEquals(emptyList(), drafts)
            assertEquals(SessionError.NotFound, viewModel.state.value.sendFailure)
            assertFalse(viewModel.state.value.isSending)
        }

    @Test
    fun `a processing file allows sending`() =
        runTest(dispatcher) {
            alwaysProcessing()
            val viewModel = withProcessingFile()
            assertTrue(viewModel.state.value.canSend())
            assertNull(viewModel.state.value.sendFailure)
            advanceUntilIdle()
        }

    @Test
    fun `the description can change while the server processes the file`() =
        runTest(dispatcher) {
            val viewModel = withProcessingFile()
            viewModel.setDescription(
                viewModel.state.value.attachments
                    .single()
                    .localId,
                "later",
            )
            assertEquals(
                "later",
                viewModel.state.value.attachments
                    .single()
                    .description,
            )
            advanceUntilIdle()
        }
}
