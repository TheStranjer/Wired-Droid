package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What the pop-up's view model shows, posts and skips. */
@OptIn(ExperimentalCoroutinesApi::class)
class ListenPromptViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val queue = AutoScrobbleTestDoubles.RecordingListenQueue()
    private val visibility = AppVisibility()
    private val first = AutoScrobbleTestDoubles.account("1")
    private val second = AutoScrobbleTestDoubles.account("2")
    private val accounts = AutoScrobbleTestDoubles.FakeAccountRepository(listOf(first, second))
    private val waiting = AutoScrobbleTestDoubles.listen("1")

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model whose prompt is collected, as the pop-up would. */
    private fun TestScope.subscribed(): ListenPromptViewModel {
        val viewModel =
            ListenPromptViewModel(
                queue = queue,
                delivery = AutoScrobbleTestDoubles.delivery(queue, diagnostics.log),
                accounts = accounts,
                visibility = visibility,
                scope = backgroundScope,
                log = diagnostics.log,
            )
        backgroundScope.launch { viewModel.prompt.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun `shows the oldest unconfirmed listen`() =
        runTest(dispatcher) {
            val signedOut = AutoScrobbleTestDoubles.account("3").key.storageKey
            val both = setOf(second.key.storageKey, signedOut, first.key.storageKey)
            queue.add(waiting.copy(id = "confirmed", isConfirmed = true))
            queue.add(waiting.copy(id = "oldest", accounts = both))
            queue.add(waiting.copy(id = "newer"))

            val viewModel = subscribed()

            val expected =
                ListenPromptUiState(
                    id = "oldest",
                    title = "Duvet",
                    artist = "bôa",
                    album = "",
                    accounts = listOf("@user1@example.social", "@user2@example.social"),
                )
            assertEquals(expected, viewModel.prompt.value)
        }

    @Test
    fun `shows nothing when nothing waits`() =
        runTest(dispatcher) {
            queue.add(waiting.copy(isConfirmed = true))

            assertNull(subscribed().prompt.value)
        }

    @Test
    fun `edits fields`() =
        runTest(dispatcher) {
            queue.add(waiting)
            val viewModel = subscribed()

            viewModel.setTitle("x")
            viewModel.setArtist("y")
            viewModel.setAlbum("z")
            runCurrent()

            val state = viewModel.prompt.value
            assertEquals(listOf("x", "y", "z"), listOf(state?.title, state?.artist, state?.album))
        }

    @Test
    fun `posts the edited listen`() =
        runTest(dispatcher) {
            val draft = waiting.draft.copy(lengthMillis = 1_000L)
            queue.add(waiting.copy(draft = draft))
            val viewModel = subscribed()
            viewModel.setTitle("x")
            viewModel.setArtist("y")
            viewModel.setAlbum("z")

            viewModel.post()
            runCurrent()

            val edited = draft.copy(title = "x", artist = "y", album = "z")
            assertEquals(listOf(waiting.id to edited), queue.confirmed)
            assertEquals(listOf(waiting.id to first.key.storageKey), queue.done)
            assertNull(viewModel.prompt.value)
            assertTrue(diagnostics.log.entries.any { it.message == "posting ${waiting.id}" })
        }

    @Test
    fun `does not post without a title`() =
        runTest(dispatcher) {
            queue.add(waiting)
            val viewModel = subscribed()
            viewModel.setTitle("  ")

            viewModel.post()
            runCurrent()

            assertTrue(queue.confirmed.isEmpty())
        }

    @Test
    fun `skips the listen`() =
        runTest(dispatcher) {
            queue.add(waiting)
            val viewModel = subscribed()

            viewModel.skip()
            runCurrent()

            assertEquals(listOf(waiting.id), queue.discarded)
            assertNull(viewModel.prompt.value)
            assertTrue(diagnostics.log.entries.any { it.message == "skipped ${waiting.id}" })
        }

    @Test
    fun `edits nothing when nothing waits`() =
        runTest(dispatcher) {
            val viewModel = subscribed()

            viewModel.setTitle("x")
            viewModel.post()
            viewModel.skip()
            runCurrent()

            assertTrue(queue.confirmed.isEmpty())
            assertTrue(queue.discarded.isEmpty())
            queue.add(waiting)
            runCurrent()
            assertEquals("Duvet", viewModel.prompt.value?.title)
        }

    @Test
    fun `sets visibility`() =
        runTest(dispatcher) {
            val viewModel = subscribed()

            viewModel.setVisible(isVisible = true)
            assertTrue(visibility.visible.value)
            viewModel.setVisible(isVisible = false)
            assertFalse(visibility.visible.value)
        }

    @Test
    fun `back puts the listen off until the app comes to the front`() =
        runTest(dispatcher) {
            queue.add(waiting)
            val viewModel = subscribed()

            viewModel.later()
            runCurrent()
            assertNull(viewModel.prompt.value)

            viewModel.setVisible(isVisible = false)
            viewModel.setVisible(isVisible = true)
            runCurrent()

            assertEquals(waiting.id, viewModel.prompt.value?.id)
            assertTrue(queue.confirmed.isEmpty())
            assertTrue(queue.discarded.isEmpty())
            assertTrue(diagnostics.log.entries.any { it.message == "listen put off" })
            assertTrue(diagnostics.log.entries.any { it.message == "put-off listens asked again" })
        }

    @Test
    fun `a put-off listen lets the next one through`() =
        runTest(dispatcher) {
            queue.add(waiting)
            queue.add(AutoScrobbleTestDoubles.listen("2"))
            val viewModel = subscribed()

            viewModel.later()
            runCurrent()

            assertEquals("2", viewModel.prompt.value?.id)
        }

    @Test
    fun `later does nothing without a listen`() =
        runTest(dispatcher) {
            val viewModel = subscribed()

            viewModel.later()
            runCurrent()

            assertNull(viewModel.prompt.value)
            assertFalse(diagnostics.log.entries.any { it.message == "listen put off" })
        }
}
