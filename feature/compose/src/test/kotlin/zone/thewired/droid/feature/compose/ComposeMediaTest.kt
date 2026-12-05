package zone.thewired.droid.feature.compose

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.session.MediaUpload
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
class ComposeMediaTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val reader = FakeMediaReader()
    private val uploads = mutableListOf<MediaUpload>()
    private val drafts = mutableListOf<PostDraft>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.publishing.upload = { media ->
            uploads += media
            Outcome.Success(attachment("id-${media.fileName}"))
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

    private fun TestScope.newViewModel(
        limits: ServerLimits = ServerLimits.DEFAULT,
        sessions: SessionProvider = SessionProvider { session },
    ): ComposeViewModel {
        val viewModel =
            ComposeViewModel(
                account = key.storageKey,
                replyToId = null,
                quoteId = null,
                dependencies =
                    ComposeTestDoubles.dependencies(
                        sessions = sessions,
                        accounts =
                            ComposeTestDoubles.FakeAccountRepository(
                                listOf(account(features = setOf(Capability.Polls), limits = limits)),
                            ),
                        log = diagnostics.log,
                        reader = reader,
                    ),
                savedState = SavedStateHandle(),
            )
        advanceUntilIdle()
        return viewModel
    }

    private fun ComposeViewModel.attachments(): List<AttachmentState> = state.value.attachments

    private fun ComposeViewModel.statuses(): List<AttachmentStatus> = attachments().map { it.status }

    @Test
    fun `attaches and uploads each file at once, in order`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.addMedia(listOf("content://m/a.png", "content://m/b.png"))
            assertEquals(
                listOf(AttachmentStatus.Uploading, AttachmentStatus.Uploading),
                viewModel.statuses(),
            )
            assertEquals(listOf("content://m/a.png", "content://m/b.png"), viewModel.attachments().map { it.uri })
            assertEquals(
                2,
                viewModel
                    .attachments()
                    .map { it.localId }
                    .distinct()
                    .size,
            )
            advanceUntilIdle()
            assertEquals(
                listOf(AttachmentStatus.Uploaded("id-a.png"), AttachmentStatus.Uploaded("id-b.png")),
                viewModel.statuses(),
            )
            assertEquals(listOf("image/png", "image/png"), viewModel.attachments().map { it.mimeType })
            assertEquals(listOf("upload a.png", "upload b.png"), session.publishing.calls)
        }

    @Test
    fun `ignores the files beyond the limit of the server`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(limits = ServerLimits.DEFAULT.copy(maxMediaAttachments = 2))
            viewModel.addMedia(listOf("content://m/a", "content://m/b", "content://m/c"))
            assertEquals(2, viewModel.attachments().size)
            assertEquals(0, viewModel.state.value.mediaSlots)
            viewModel.addMedia(listOf("content://m/d"))
            advanceUntilIdle()
            assertEquals(2, viewModel.attachments().size)
            assertEquals(listOf("content://m/a", "content://m/b"), reader.reads)
        }

    @Test
    fun `counts the free slots while files are added and removed`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(4, viewModel.state.value.mediaSlots)
            viewModel.addMedia(listOf("content://m/a"))
            assertEquals(3, viewModel.state.value.mediaSlots)
            viewModel.removeMedia(viewModel.attachments().single().localId)
            assertEquals(4, viewModel.state.value.mediaSlots)
        }

    @Test
    fun `adding nothing changes nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.addMedia(emptyList())
            advanceUntilIdle()
            assertEquals(emptyList(), viewModel.attachments())
        }

    @Test
    fun `a failed upload can be retried`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            session.publishing.upload = { Outcome.Failure(SessionError.NotFound) }
            viewModel.addMedia(listOf("content://m/a"))
            advanceUntilIdle()
            val id = viewModel.attachments().single().localId
            assertEquals(listOf<AttachmentStatus>(AttachmentStatus.Failed(SessionError.NotFound)), viewModel.statuses())
            session.publishing.upload = { Outcome.Success(attachment("again")) }
            viewModel.retryUpload(id)
            assertEquals(listOf<AttachmentStatus>(AttachmentStatus.Uploading), viewModel.statuses())
            advanceUntilIdle()
            assertEquals(listOf<AttachmentStatus>(AttachmentStatus.Uploaded("again")), viewModel.statuses())
            assertEquals(listOf("content://m/a", "content://m/a"), reader.reads)
        }

    @Test
    fun `retry does nothing for a file that is uploading, uploaded or gone`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.addMedia(listOf("content://m/a"))
            val id = viewModel.attachments().single().localId
            viewModel.retryUpload(id)
            advanceUntilIdle()
            viewModel.retryUpload(id)
            viewModel.retryUpload("nonsense")
            advanceUntilIdle()
            assertEquals(listOf("upload a"), session.publishing.calls)
        }

    @Test
    fun `a file that cannot be read fails without an upload`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            reader.unreadable += "content://m/gone"
            viewModel.addMedia(listOf("content://m/gone"))
            advanceUntilIdle()
            assertEquals(listOf<AttachmentStatus>(AttachmentStatus.Failed(SessionError.NotFound)), viewModel.statuses())
            assertEquals(emptyList(), session.publishing.calls)
        }

    @Test
    fun `without a session the upload fails as signed out`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            viewModel.addMedia(listOf("content://m/a"))
            advanceUntilIdle()
            val failed = AttachmentStatus.Failed(SessionError.Unauthorized)
            assertEquals(listOf<AttachmentStatus>(failed), viewModel.statuses())
        }

    @Test
    fun `sends the description the file has when it is uploaded`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.addMedia(listOf("content://m/a"))
            viewModel.setDescription(viewModel.attachments().single().localId, "a cat on a keyboard")
            advanceUntilIdle()
            assertEquals(listOf("a cat on a keyboard"), uploads.map { it.description })
            assertEquals("a cat on a keyboard", viewModel.attachments().single().description)
            assertEquals("a cat on a keyboard", viewModel.attachments().single().sentDescription)
        }

    @Test
    fun `a description typed while the file is read still goes with it`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            reader.gate = CompletableDeferred()
            viewModel.addMedia(listOf("content://m/a"))
            advanceUntilIdle()
            viewModel.setDescription(viewModel.attachments().single().localId, "typed late")
            reader.gate?.complete(Unit)
            advanceUntilIdle()
            assertEquals(listOf("typed late"), uploads.map { it.description })
        }

    @Test
    fun `the description can change after the upload`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.addMedia(listOf("content://m/a"))
            advanceUntilIdle()
            viewModel.setDescription(viewModel.attachments().single().localId, "later")
            val attachment = viewModel.attachments().single()
            assertEquals("later", attachment.description)
            assertEquals("", attachment.sentDescription)
            assertTrue(attachment.isDescriptionChanged)
        }

    @Test
    fun `a retry sends the description changed after the failure`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            session.publishing.upload = { Outcome.Failure(SessionError.NotFound) }
            viewModel.addMedia(listOf("content://m/a"))
            advanceUntilIdle()
            val id = viewModel.attachments().single().localId
            viewModel.setDescription(id, "fixed")
            session.publishing.upload = { media ->
                uploads += media
                Outcome.Success(attachment("ok"))
            }
            viewModel.retryUpload(id)
            advanceUntilIdle()
            assertEquals(listOf("fixed"), uploads.map { it.description })
        }

    @Test
    fun `removes a file, and the sensitive flag with the last one`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.addMedia(listOf("content://m/a", "content://m/b"))
            advanceUntilIdle()
            viewModel.toggleSensitive()
            viewModel.removeMedia(viewModel.attachments().first().localId)
            assertEquals(listOf("content://m/b"), viewModel.attachments().map { it.uri })
            assertTrue(viewModel.state.value.isSensitive)
            viewModel.removeMedia(viewModel.attachments().single().localId)
            assertEquals(emptyList(), viewModel.attachments())
            assertFalse(viewModel.state.value.isSensitive)
        }

    @Test
    fun `a file removed while it is read or sent stays removed`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            reader.gate = CompletableDeferred()
            viewModel.addMedia(listOf("content://m/a"))
            advanceUntilIdle()
            viewModel.removeMedia(viewModel.attachments().single().localId)
            reader.gate?.complete(Unit)
            advanceUntilIdle()
            assertEquals(emptyList(), viewModel.attachments())
            assertEquals(emptyList(), session.publishing.calls)
            val release = CompletableDeferred<Unit>()
            session.publishing.upload = {
                release.await()
                Outcome.Success(attachment("late"))
            }
            viewModel.addMedia(listOf("content://m/b"))
            advanceUntilIdle()
            viewModel.removeMedia(viewModel.attachments().single().localId)
            release.complete(Unit)
            advanceUntilIdle()
            assertEquals(emptyList(), viewModel.attachments())
        }

    @Test
    fun `flips the sensitive flag only while there is media`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.toggleSensitive()
            assertFalse(viewModel.state.value.isSensitive)
            viewModel.addMedia(listOf("content://m/a"))
            viewModel.toggleSensitive()
            assertTrue(viewModel.state.value.isSensitive)
            viewModel.toggleSensitive()
            assertFalse(viewModel.state.value.isSensitive)
        }

    @Test
    fun `media and a poll exclude each other`() =
        runTest(dispatcher) {
            val withMedia = newViewModel()
            withMedia.addMedia(listOf("content://m/a"))
            withMedia.addPoll()
            assertEquals(null, withMedia.state.value.poll)
            assertFalse(withMedia.state.value.isPollAllowed)
            val withPoll = newViewModel()
            withPoll.addPoll()
            withPoll.addMedia(listOf("content://m/a"))
            advanceUntilIdle()
            assertEquals(emptyList(), withPoll.attachments())
            assertEquals(0, withPoll.state.value.mediaSlots)
            assertFalse(withPoll.state.value.isPollAllowed)
        }

    @Test
    fun `can send only when every file is uploaded, and without text`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertFalse(viewModel.state.value.canSend())
            session.publishing.upload = { Outcome.Failure(SessionError.NotFound) }
            viewModel.addMedia(listOf("content://m/a"))
            typeInto(viewModel.textField, "hello")
            assertFalse(viewModel.state.value.canSend())
            advanceUntilIdle()
            assertFalse(viewModel.state.value.canSend())
            session.publishing.upload = { Outcome.Success(attachment("ok")) }
            viewModel.retryUpload(viewModel.attachments().single().localId)
            assertFalse(viewModel.state.value.canSend())
            advanceUntilIdle()
            assertTrue(viewModel.state.value.canSend())
            typeInto(viewModel.textField, "")
            assertTrue(viewModel.state.value.canSend())
        }

    @Test
    fun `sends the uploaded ids in the order of the files with the sensitive flag`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val release = CompletableDeferred<Unit>()
            session.publishing.upload = { media ->
                if (media.fileName == "a") release.await()
                Outcome.Success(attachment("id-${media.fileName}"))
            }
            viewModel.addMedia(listOf("content://m/a", "content://m/b"))
            advanceUntilIdle()
            assertEquals(
                listOf(AttachmentStatus.Uploading, AttachmentStatus.Uploaded("id-b")),
                viewModel.statuses(),
            )
            release.complete(Unit)
            advanceUntilIdle()
            viewModel.toggleSensitive()
            viewModel.selectVisibility(Visibility.Unlisted)
            viewModel.send()
            advanceUntilIdle()
            assertEquals(
                listOf(
                    PostDraft(
                        text = "",
                        visibility = Visibility.Unlisted,
                        isSensitive = true,
                        mediaIds = listOf("id-a", "id-b"),
                    ),
                ),
                drafts,
            )
        }
}
