package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.session.Cursor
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

/** Tests what the emoji packs view model loads and changes. */
@OptIn(ExperimentalCoroutinesApi::class)
class EmojiPacksViewModelTest {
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

    /** Points the main dispatcher at the test one and serves one pack. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.admin.emojiPacks.packs = { page(listOf(blobs)) }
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
        EmojiPacksViewModel(account = key.storageKey, sessions = sessions, log = diagnostics.log)

    @Test
    fun `lists the server's packs`() =
        runTest(dispatcher) {
            assertEquals(listOf(blobs), newViewModel().packs.asSnapshot())
            assertEquals(listOf("packs null"), session.admin.emojiPacks.calls)
        }

    @Test
    fun `pages through packs`() =
        runTest(dispatcher) {
            val cats = AdminSamples.emojiPack("cats")
            session.admin.emojiPacks.packs = { cursor ->
                if (cursor == null) page(listOf(blobs), next = Cursor("page=2")) else page(listOf(cats))
            }
            assertEquals(listOf(blobs, cats), newViewModel().packs.asSnapshot())
            assertEquals(listOf("packs null", "packs page=2"), session.admin.emojiPacks.calls)
        }

    @Test
    fun `a failed load shows no packs`() =
        runTest(dispatcher) {
            session.admin.emojiPacks.packs = { Outcome.Failure(SessionError.Forbidden) }
            val shown = newViewModel().packs.asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT })
            assertTrue(shown.isEmpty())
        }

    @Test
    fun `without a session the account counts as signed out`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val shown = viewModel.packs.asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT })
            viewModel.newPackName.setTextAndPlaceCursorAtEnd("new")
            viewModel.createPack()
            runCurrent()
            assertTrue(shown.isEmpty())
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            assertTrue(
                session.admin.emojiPacks.calls
                    .isEmpty(),
            )
        }

    @Test
    fun `creates a pack, clears the name and loads the list again`() =
        runTest(dispatcher) {
            session.admin.emojiPacks.create = { Outcome.Success(Unit) }
            val viewModel = newViewModel()
            viewModel.packs.asSnapshot()
            viewModel.newPackName.setTextAndPlaceCursorAtEnd(" new ")
            viewModel.createPack()
            assertTrue(viewModel.state.value.isBusy)
            runCurrent()
            viewModel.packs.asSnapshot()
            assertEquals(listOf("packs null", "create new", "packs null"), session.admin.emojiPacks.calls)
            assertEquals("", viewModel.newPackName.text.toString())
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `a blank name creates nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.newPackName.setTextAndPlaceCursorAtEnd("  ")
            viewModel.createPack()
            runCurrent()
            assertFalse(viewModel.state.value.isBusy)
            assertTrue(
                session.admin.emojiPacks.calls
                    .isEmpty(),
            )
        }

    @Test
    fun `a refused name keeps the name and shows the error`() =
        runTest(dispatcher) {
            val refusal = SessionError.Server(400, "Pack already exists")
            session.admin.emojiPacks.create = { Outcome.Failure(refusal) }
            val viewModel = newViewModel()
            viewModel.newPackName.setTextAndPlaceCursorAtEnd("new")
            viewModel.createPack()
            runCurrent()
            assertEquals(refusal, viewModel.state.value.error)
            assertEquals("new", viewModel.newPackName.text.toString())
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `a second create while busy is ignored`() =
        runTest(dispatcher) {
            session.admin.emojiPacks.create = { Outcome.Success(Unit) }
            val viewModel = newViewModel()
            viewModel.newPackName.setTextAndPlaceCursorAtEnd("new")
            viewModel.createPack()
            viewModel.createPack()
            runCurrent()
            assertEquals(listOf("create new"), session.admin.emojiPacks.calls)
        }

    @Test
    fun `reloads the emoji and says so until dismissed`() =
        runTest(dispatcher) {
            session.admin.emojiPacks.reload = { Outcome.Success(Unit) }
            val viewModel = newViewModel()
            viewModel.reload()
            runCurrent()
            assertTrue(viewModel.state.value.isReloaded)
            assertEquals(listOf("reload"), session.admin.emojiPacks.calls)
            viewModel.dismissNotice()
            assertFalse(viewModel.state.value.isReloaded)
        }

    @Test
    fun `a failed reload shows the error until dismissed`() =
        runTest(dispatcher) {
            session.admin.emojiPacks.reload = { Outcome.Failure(SessionError.Forbidden) }
            val viewModel = newViewModel()
            viewModel.reload()
            runCurrent()
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isReloaded)
            viewModel.dismissError()
            assertNull(viewModel.state.value.error)
        }
}
