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
import zone.thewired.droid.core.datastore.StoredDraft
import zone.thewired.droid.core.datastore.StoredDraftMedia
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.FakeDraftStore
import zone.thewired.droid.feature.compose.ComposeTestDoubles.FakeMediaReader
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import zone.thewired.droid.feature.compose.ComposeTestDoubles.attachment
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** Bringing back the files of a restored draft, through the view model. */
@OptIn(ExperimentalCoroutinesApi::class)
class ComposeDraftMediaTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val reader = FakeMediaReader()
    private val store = FakeDraftStore()
    private val uploaded = mutableListOf<MediaUpload>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.publishing.upload = { media ->
            uploaded += media
            Outcome.Success(attachment("id-${media.fileName}"))
        }
        session.publishing.media = { id -> Outcome.Success(attachment(id)) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun file(
        mediaId: String?,
        name: String = "a.png",
    ) = StoredDraftMedia(
        uri = "content://m/$name",
        mimeType = "image/png",
        description = "a cat",
        mediaId = mediaId,
        sentDescription = if (mediaId == null) "" else "a cat",
    )

    private fun keep(vararg media: StoredDraftMedia) {
        val draft =
            StoredDraft(
                context = "new",
                text = "kept words",
                spoilerText = "",
                isSpoilerShown = false,
                visibility = Visibility.Public,
                isSensitive = false,
                isMarkdown = true,
                media = media.toList(),
                poll = null,
                addressed = emptyList(),
                idempotencyKey = "kept-key",
                scheduledAt = null,
                language = null,
                savedAt = Instant.fromEpochMilliseconds(500),
            )
        store.kept.value = mapOf(key.storageKey to listOf(draft))
    }

    private fun newViewModel() =
        ComposeViewModel(
            account = key.storageKey,
            replyToId = null,
            quoteId = null,
            dependencies =
                ComposeTestDoubles.dependencies(
                    sessions = { session },
                    accounts = ComposeTestDoubles.FakeAccountRepository(listOf(account())),
                    log = diagnostics.log,
                    reader = reader,
                    drafts = store,
                ),
            savedState = SavedStateHandle(),
        )

    private fun TestScope.restored(): ComposeViewModel {
        val viewModel = newViewModel()
        advanceUntilIdle()
        return viewModel
    }

    private fun ComposeViewModel.statuses(): List<AttachmentStatus> = state.value.attachments.map { it.status }

    @Test
    fun `a restored file the server has comes back uploaded`() =
        runTest(dispatcher) {
            keep(file(mediaId = "m1"))
            val viewModel = restored()
            val expected =
                AttachmentState(
                    localId = "media-1",
                    uri = "content://m/a.png",
                    mimeType = "image/png",
                    description = "a cat",
                    status = AttachmentStatus.Uploaded("m1"),
                    sentDescription = "a cat",
                )
            assertEquals(listOf(expected), viewModel.state.value.attachments)
            assertEquals(listOf("media m1"), session.publishing.calls)
        }

    @Test
    fun `a restored file still processing waits like a fresh upload`() =
        runTest(dispatcher) {
            val checks = ArrayDeque<MediaAttachment>()
            checks += attachment("m1").copy(url = "")
            session.publishing.media = { id -> Outcome.Success(checks.removeFirstOrNull() ?: attachment(id)) }
            keep(file(mediaId = "m1"))
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(listOf<AttachmentStatus>(AttachmentStatus.Processing("m1")), viewModel.statuses())
            advanceUntilIdle()
            assertEquals(listOf<AttachmentStatus>(AttachmentStatus.Uploaded("m1")), viewModel.statuses())
            assertEquals(listOf("media m1", "media m1"), session.publishing.calls)
        }

    @Test
    fun `a restored file the server lost is dropped and counted`() =
        runTest(dispatcher) {
            session.publishing.media = { Outcome.Failure(SessionError.NotFound) }
            keep(file(mediaId = "m1"))
            val viewModel = restored()
            assertEquals(emptyList(), viewModel.statuses())
            assertEquals(1, viewModel.state.value.expiredMediaCount)
        }

    @Test
    fun `every restored file the server lost is counted`() =
        runTest(dispatcher) {
            session.publishing.media = { Outcome.Failure(SessionError.NotFound) }
            keep(file(mediaId = "m1"), file(mediaId = "m2", name = "b.png"))
            val viewModel = restored()
            assertEquals(emptyList(), viewModel.statuses())
            assertEquals(2, viewModel.state.value.expiredMediaCount)
        }

    @Test
    fun `a restored file without an answer counts as uploaded`() =
        runTest(dispatcher) {
            session.publishing.media = { Outcome.Failure(SessionError.Network("down")) }
            keep(file(mediaId = "m1"))
            val viewModel = restored()
            assertEquals(listOf<AttachmentStatus>(AttachmentStatus.Uploaded("m1")), viewModel.statuses())
        }

    @Test
    fun `a restored file that never reached the server is uploaded again`() =
        runTest(dispatcher) {
            val read = CompletableDeferred<Unit>()
            reader.gate = read
            keep(file(mediaId = null))
            val viewModel = restored()
            assertEquals(listOf<AttachmentStatus>(AttachmentStatus.Uploading), viewModel.statuses())
            read.complete(Unit)
            advanceUntilIdle()
            assertEquals(listOf("upload a.png"), session.publishing.calls)
            assertEquals(listOf("a cat"), uploaded.map { it.description })
            assertEquals(listOf<AttachmentStatus>(AttachmentStatus.Uploaded("id-a.png")), viewModel.statuses())
        }

    @Test
    fun `a restored file removed while it is checked stays removed`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Unit>()
            session.publishing.media = { id ->
                answer.await()
                Outcome.Success(attachment(id))
            }
            keep(file(mediaId = "m1"))
            val viewModel = restored()
            viewModel.removeMedia("media-1")
            answer.complete(Unit)
            advanceUntilIdle()
            assertEquals(emptyList(), viewModel.statuses())
        }

    @Test
    fun `dismissing the note clears the count`() =
        runTest(dispatcher) {
            session.publishing.media = { Outcome.Failure(SessionError.NotFound) }
            keep(file(mediaId = "m1"))
            val viewModel = restored()
            viewModel.dismissExpiredMedia()
            assertEquals(0, viewModel.state.value.expiredMediaCount)
        }

    @Test
    fun `restored files get their own local ids after new ones`() =
        runTest(dispatcher) {
            keep(file(mediaId = "m1"), file(mediaId = "m2", name = "b.png"))
            val viewModel = restored()
            viewModel.addMedia(listOf("content://m/c.png"))
            advanceUntilIdle()
            val ids =
                viewModel.state.value.attachments
                    .map { it.localId }
            assertEquals(listOf("media-1", "media-2", "media-3"), ids)
        }

    @Test
    fun `a draft without files restores none`() =
        runTest(dispatcher) {
            keep()
            val viewModel = restored()
            assertEquals(emptyList(), viewModel.statuses())
            assertEquals(emptyList(), session.publishing.calls)
        }
}
