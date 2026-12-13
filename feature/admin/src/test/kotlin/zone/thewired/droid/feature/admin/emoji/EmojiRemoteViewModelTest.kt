package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Tests what the get-packs view model lists and adds. */
@OptIn(ExperimentalCoroutinesApi::class)
class EmojiRemoteViewModelTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The dispatcher that stands in for the main one. */
    private val dispatcher = StandardTestDispatcher()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** The pack the other server shares. */
    private val blobs = AdminSamples.emojiPack("blobs")

    /** A reader that can read one picked archive. */
    private val reader =
        AdminFileReader { uri ->
            if (uri == "content://zip") {
                MediaUpload(
                    fileName = "blobs.zip",
                    mimeType = "application/zip",
                    description = "",
                    bytes = byteArrayOf(1),
                )
            } else {
                null
            }
        }

    /** Points the main dispatcher at the test one, shares one pack and accepts every change. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.admin.emojiPacks.remotePacks = { _, _ -> page(listOf(blobs)) }
        session.admin.emojiPacks.download = { _, _, _ -> Outcome.Success(Unit) }
        session.admin.emojiPacks.importFromDisk = { Outcome.Success(listOf("cats")) }
        session.admin.emojiPacks.uploadArchive = { _, _ -> Outcome.Success(Unit) }
    }

    /** Puts the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A page of [packs] that continues at [next]. */
    private fun page(
        packs: List<AdminEmojiPack>,
        next: Cursor? = null,
    ): Outcome<Page<AdminEmojiPack>> = Outcome.Success(Page(packs, next, previous = null))

    /** A view model of the test account. */
    private fun newViewModel(sessions: SessionProvider = SessionProvider { session }) =
        EmojiRemoteViewModel(account = key.storageKey, sessions = sessions, reader = reader, log = diagnostics.log)

    /** A view model that has browsed `other.example`. */
    private fun TestScope.browsingViewModel(): EmojiRemoteViewModel {
        val viewModel = newViewModel()
        viewModel.serverField.setTextAndPlaceCursorAtEnd("other.example")
        viewModel.browse()
        runCurrent()
        return viewModel
    }

    @Test
    fun `lists nothing before a browse`() =
        runTest(dispatcher) {
            assertTrue(newViewModel().packs.asSnapshot().isEmpty())
            assertTrue(
                session.admin.emojiPacks.calls
                    .isEmpty(),
            )
        }

    @Test
    fun `browsing lists the server's packs`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.serverField.setTextAndPlaceCursorAtEnd(" other.example ")
            viewModel.browse()
            assertEquals(listOf(blobs), viewModel.packs.asSnapshot())
            assertTrue("remotePacks other.example null" in session.admin.emojiPacks.calls)
            assertEquals("other.example", viewModel.state.value.server)
        }

    @Test
    fun `pages through the server's packs`() =
        runTest(dispatcher) {
            val cats = AdminSamples.emojiPack("cats")
            session.admin.emojiPacks.remotePacks = { _, cursor ->
                if (cursor == null) page(listOf(blobs), next = Cursor("page=2")) else page(listOf(cats))
            }
            assertEquals(listOf(blobs, cats), browsingViewModel().packs.asSnapshot())
            assertEquals(
                listOf("remotePacks other.example null", "remotePacks other.example page=2"),
                session.admin.emojiPacks.calls,
            )
        }

    @Test
    fun `a blank server is not browsed`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.serverField.setTextAndPlaceCursorAtEnd("  ")
            viewModel.browse()
            assertTrue(viewModel.packs.asSnapshot().isEmpty())
            assertNull(viewModel.state.value.server)
            assertTrue(
                session.admin.emojiPacks.calls
                    .isEmpty(),
            )
        }

    @Test
    fun `a server that cannot be reached shows no packs`() =
        runTest(dispatcher) {
            val failure = SessionError.Server(500, "Could not fetch the pack list")
            session.admin.emojiPacks.remotePacks = { _, _ -> Outcome.Failure(failure) }
            val viewModel = browsingViewModel()
            val shown = viewModel.packs.asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT })
            assertTrue(shown.isEmpty())
        }

    @Test
    fun `downloads a pack under its own name`() =
        runTest(dispatcher) {
            val viewModel = browsingViewModel()
            viewModel.download(blobs, "  ")
            assertTrue(viewModel.state.value.isBusy)
            runCurrent()
            assertEquals(listOf("download other.example blobs blobs"), session.admin.emojiPacks.calls)
            assertEquals("blobs", viewModel.state.value.added)
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `downloads a pack under a new name`() =
        runTest(dispatcher) {
            val viewModel = browsingViewModel()
            viewModel.download(blobs, "theirs")
            runCurrent()
            assertEquals(listOf("download other.example blobs theirs"), session.admin.emojiPacks.calls)
            assertEquals("theirs", viewModel.state.value.added)
        }

    @Test
    fun `nothing downloads before a browse`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.download(blobs, "theirs")
            runCurrent()
            assertFalse(viewModel.state.value.isBusy)
            assertTrue(
                session.admin.emojiPacks.calls
                    .isEmpty(),
            )
        }

    @Test
    fun `a refused download shows the server's reason`() =
        runTest(dispatcher) {
            val refusal = SessionError.Server(400, "Pack already exists")
            session.admin.emojiPacks.download = { _, _, _ -> Outcome.Failure(refusal) }
            val viewModel = browsingViewModel()
            viewModel.download(blobs, "")
            runCurrent()
            assertEquals(refusal, viewModel.state.value.error)
            assertNull(viewModel.state.value.added)
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `imports packs from disk`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.importFromDisk()
            runCurrent()
            assertEquals(listOf("cats"), viewModel.state.value.imported)
            assertEquals(listOf("importFromDisk"), session.admin.emojiPacks.calls)
        }

    @Test
    fun `an import with nothing new says so`() =
        runTest(dispatcher) {
            session.admin.emojiPacks.importFromDisk = { Outcome.Success(emptyList()) }
            val viewModel = newViewModel()
            viewModel.importFromDisk()
            runCurrent()
            assertEquals(emptyList(), viewModel.state.value.imported)
        }

    @Test
    fun `uploads a zip under the typed name`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.archiveName.setTextAndPlaceCursorAtEnd(" zipped ")
            viewModel.uploadArchive("content://zip")
            assertTrue(viewModel.state.value.isBusy)
            runCurrent()
            assertEquals(listOf("uploadArchive zipped blobs.zip"), session.admin.emojiPacks.calls)
            assertEquals("zipped", viewModel.state.value.added)
            assertEquals("", viewModel.archiveName.text.toString())
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `an unreadable zip is caught before asking the server`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.archiveName.setTextAndPlaceCursorAtEnd("zipped")
            viewModel.uploadArchive("content://gone")
            runCurrent()
            assertEquals(EmojiPackProblem.UnreadableFile, viewModel.state.value.problem)
            assertFalse(viewModel.state.value.isBusy)
            assertTrue(
                session.admin.emojiPacks.calls
                    .isEmpty(),
            )
        }

    @Test
    fun `a zip without a name is not uploaded`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.archiveName.setTextAndPlaceCursorAtEnd("  ")
            viewModel.uploadArchive("content://zip")
            runCurrent()
            assertFalse(viewModel.state.value.isBusy)
            assertTrue(
                session.admin.emojiPacks.calls
                    .isEmpty(),
            )
        }

    @Test
    fun `changes wait for each other`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.archiveName.setTextAndPlaceCursorAtEnd("zipped")
            viewModel.importFromDisk()
            viewModel.importFromDisk()
            viewModel.uploadArchive("content://zip")
            runCurrent()
            assertEquals(listOf("importFromDisk"), session.admin.emojiPacks.calls)
        }

    @Test
    fun `dismissing clears every notice`() =
        runTest(dispatcher) {
            val viewModel = browsingViewModel()
            viewModel.download(blobs, "")
            runCurrent()
            viewModel.importFromDisk()
            runCurrent()
            viewModel.archiveName.setTextAndPlaceCursorAtEnd("zipped")
            viewModel.uploadArchive("content://gone")
            runCurrent()
            session.admin.emojiPacks.importFromDisk = { Outcome.Failure(SessionError.Forbidden) }
            viewModel.importFromDisk()
            runCurrent()
            assertEquals(
                EmojiRemoteUiState(
                    server = "other.example",
                    added = "blobs",
                    imported = listOf("cats"),
                    problem = EmojiPackProblem.UnreadableFile,
                    error = SessionError.Forbidden,
                ),
                viewModel.state.value,
            )
            viewModel.dismiss()
            assertEquals(EmojiRemoteUiState(server = "other.example"), viewModel.state.value)
        }

    @Test
    fun `without a session the account counts as signed out`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            viewModel.importFromDisk()
            runCurrent()
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            viewModel.serverField.setTextAndPlaceCursorAtEnd("other.example")
            viewModel.browse()
            val shown = viewModel.packs.asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT })
            assertTrue(shown.isEmpty())
            assertTrue(
                session.admin.emojiPacks.calls
                    .isEmpty(),
            )
        }
}
