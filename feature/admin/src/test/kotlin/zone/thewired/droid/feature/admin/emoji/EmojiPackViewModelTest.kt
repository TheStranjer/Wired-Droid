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
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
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

/** Tests what the emoji pack view model loads and changes. */
@OptIn(ExperimentalCoroutinesApi::class)
class EmojiPackViewModelTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The dispatcher that stands in for the main one. */
    private val dispatcher = StandardTestDispatcher()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** The pack the server has. */
    private val blobs = AdminSamples.emojiPack("blobs")

    /** The emoji the pack holds. */
    private val blob = AdminSamples.packEmoji("blob")

    /** A reader that can read one picked file. */
    private val reader =
        AdminFileReader { uri ->
            if (uri == "content://ok") {
                MediaUpload(fileName = "new.png", mimeType = "image/png", description = "", bytes = byteArrayOf(1))
            } else {
                null
            }
        }

    /** Points the main dispatcher at the test one and serves one pack with one emoji. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.admin.emojiPacks.pack = { Outcome.Success(blobs) }
        session.admin.emojiPacks.emoji = { _, _ -> Outcome.Success(Page(listOf(blob), null, null)) }
    }

    /** Puts the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model of the pack "blobs" of the test account. */
    private fun newViewModel(sessions: SessionProvider = SessionProvider { session }) =
        EmojiPackViewModel(
            account = key.storageKey,
            packName = "blobs",
            sessions = sessions,
            reader = reader,
            log = diagnostics.log,
        )

    /** A view model that has finished its first load. */
    private fun TestScope.loadedViewModel(): EmojiPackViewModel {
        val viewModel = newViewModel()
        runCurrent()
        return viewModel
    }

    /** How many times the server has been asked [call]. */
    private fun count(call: String): Int =
        session.admin.emojiPacks.calls
            .count { it == call }

    /** Whether the server has been asked to add an emoji. */
    private fun hasAddCall(): Boolean =
        session.admin.emojiPacks.calls
            .any { it.startsWith("addEmoji") }

    @Test
    fun `loads the pack and fills the metadata fields`() =
        runTest(dispatcher) {
            val viewModel = loadedViewModel()
            assertEquals(blobs, viewModel.state.value.pack)
            assertFalse(viewModel.state.value.isLoading)
            assertTrue(viewModel.state.value.isSharedDraft)
            assertEquals("Blob emoji", viewModel.description.text.toString())
            assertEquals("Apache 2.0", viewModel.license.text.toString())
            assertEquals("https://blobs.example", viewModel.homepage.text.toString())
            assertEquals("", viewModel.fallbackSource.text.toString())
        }

    @Test
    fun `a failed load keeps the error and a retry loads again`() =
        runTest(dispatcher) {
            session.admin.emojiPacks.pack = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = loadedViewModel()
            assertEquals(SessionError.NotFound, viewModel.state.value.error)
            assertNull(viewModel.state.value.pack)
            assertFalse(viewModel.state.value.isLoading)
            session.admin.emojiPacks.pack = { Outcome.Success(blobs) }
            viewModel.reload()
            assertTrue(viewModel.state.value.isLoading)
            runCurrent()
            assertEquals(blobs, viewModel.state.value.pack)
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `lists the pack's emoji`() =
        runTest(dispatcher) {
            assertEquals(listOf(blob), loadedViewModel().emoji.asSnapshot())
            assertTrue("emoji blobs null" in session.admin.emojiPacks.calls)
        }

    @Test
    fun `a failed emoji load shows none`() =
        runTest(dispatcher) {
            session.admin.emojiPacks.emoji = { _, _ -> Outcome.Failure(SessionError.Forbidden) }
            val shown = loadedViewModel().emoji.asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT })
            assertTrue(shown.isEmpty())
        }

    @Test
    fun `saves the edited metadata with the share draft`() =
        runTest(dispatcher) {
            var saved: AdminEmojiPackMetadata? = null
            session.admin.emojiPacks.updateMetadata = { _, metadata ->
                saved = metadata
                Outcome.Success(metadata)
            }
            val viewModel = loadedViewModel()
            viewModel.description.setTextAndPlaceCursorAtEnd("Blobs")
            viewModel.setShared(false)
            assertFalse(viewModel.state.value.isSharedDraft)
            viewModel.saveMetadata()
            runCurrent()
            assertEquals("Blobs", saved?.description)
            assertEquals(false, saved?.isShared)
            assertEquals(2, count("pack blobs"))
        }

    @Test
    fun `adds an emoji from a picked file and clears the shortcode`() =
        runTest(dispatcher) {
            session.admin.emojiPacks.addEmoji = { _, _, _ -> Outcome.Success(Unit) }
            val viewModel = loadedViewModel()
            viewModel.emoji.asSnapshot()
            viewModel.newShortcode.setTextAndPlaceCursorAtEnd("new")
            viewModel.addEmoji("content://ok")
            assertTrue(viewModel.state.value.isBusy)
            runCurrent()
            viewModel.emoji.asSnapshot()
            assertTrue("addEmoji blobs new new.png" in session.admin.emojiPacks.calls)
            assertEquals("", viewModel.newShortcode.text.toString())
            assertEquals(2, count("emoji blobs null"))
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `a bad shortcode is caught before asking the server`() =
        runTest(dispatcher) {
            val viewModel = loadedViewModel()
            viewModel.newShortcode.setTextAndPlaceCursorAtEnd("bad code")
            viewModel.addEmoji("content://ok")
            runCurrent()
            assertEquals(EmojiPackProblem.BadShortcode, viewModel.state.value.problem)
            assertFalse(hasAddCall())
        }

    @Test
    fun `an unreadable file is caught before asking the server`() =
        runTest(dispatcher) {
            val viewModel = loadedViewModel()
            viewModel.newShortcode.setTextAndPlaceCursorAtEnd("new")
            viewModel.addEmoji("content://gone")
            runCurrent()
            assertEquals(EmojiPackProblem.UnreadableFile, viewModel.state.value.problem)
            assertFalse(viewModel.state.value.isBusy)
            assertFalse(hasAddCall())
        }

    @Test
    fun `a refused emoji shows the server's reason`() =
        runTest(dispatcher) {
            val refusal = SessionError.Server(409, "exists")
            session.admin.emojiPacks.addEmoji = { _, _, _ -> Outcome.Failure(refusal) }
            val viewModel = loadedViewModel()
            viewModel.newShortcode.setTextAndPlaceCursorAtEnd("new")
            viewModel.addEmoji("content://ok")
            runCurrent()
            assertEquals(refusal, viewModel.state.value.error)
            assertEquals("new", viewModel.newShortcode.text.toString())
        }

    @Test
    fun `renames an emoji`() =
        runTest(dispatcher) {
            session.admin.emojiPacks.renameEmoji = { _, _, _ -> Outcome.Success(Unit) }
            val viewModel = loadedViewModel()
            viewModel.renameEmoji(blob, " blob2 ")
            runCurrent()
            assertTrue("renameEmoji blobs blob blob2" in session.admin.emojiPacks.calls)
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `renaming to the same or a bad shortcode does nothing or says why`() =
        runTest(dispatcher) {
            val viewModel = loadedViewModel()
            viewModel.renameEmoji(blob, "blob")
            runCurrent()
            assertNull(viewModel.state.value.problem)
            viewModel.renameEmoji(blob, "a b")
            runCurrent()
            assertEquals(EmojiPackProblem.BadShortcode, viewModel.state.value.problem)
            assertEquals(listOf("pack blobs"), session.admin.emojiPacks.calls)
        }

    @Test
    fun `deletes an emoji`() =
        runTest(dispatcher) {
            session.admin.emojiPacks.deleteEmoji = { _, _ -> Outcome.Success(Unit) }
            val viewModel = loadedViewModel()
            viewModel.deleteEmoji("blob")
            runCurrent()
            assertTrue("deleteEmoji blobs blob" in session.admin.emojiPacks.calls)
            assertEquals(2, count("pack blobs"))
        }

    @Test
    fun `deleting the pack marks it deleted`() =
        runTest(dispatcher) {
            session.admin.emojiPacks.delete = { Outcome.Success(Unit) }
            val viewModel = loadedViewModel()
            viewModel.deletePack()
            runCurrent()
            assertTrue("delete blobs" in session.admin.emojiPacks.calls)
            assertTrue(viewModel.state.value.isDeleted)
        }

    @Test
    fun `a failed pack delete keeps the pack`() =
        runTest(dispatcher) {
            session.admin.emojiPacks.delete = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = loadedViewModel()
            viewModel.deletePack()
            runCurrent()
            assertFalse(viewModel.state.value.isDeleted)
            assertEquals(SessionError.NotFound, viewModel.state.value.error)
        }

    @Test
    fun `changes wait for each other`() =
        runTest(dispatcher) {
            session.admin.emojiPacks.deleteEmoji = { _, _ -> Outcome.Success(Unit) }
            val viewModel = loadedViewModel()
            viewModel.newShortcode.setTextAndPlaceCursorAtEnd("new")
            viewModel.deleteEmoji("blob")
            viewModel.deleteEmoji("blob")
            viewModel.addEmoji("content://ok")
            runCurrent()
            assertEquals(1, count("deleteEmoji blobs blob"))
            assertFalse(hasAddCall())
        }

    @Test
    fun `dismissing clears the problem and the error`() =
        runTest(dispatcher) {
            session.admin.emojiPacks.delete = { Outcome.Failure(SessionError.Forbidden) }
            val viewModel = loadedViewModel()
            viewModel.deletePack()
            runCurrent()
            viewModel.renameEmoji(blob, "a b")
            viewModel.dismissError()
            assertNull(viewModel.state.value.problem)
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `without a session the account counts as signed out`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            runCurrent()
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            assertTrue(
                session.admin.emojiPacks.calls
                    .isEmpty(),
            )
        }
}
