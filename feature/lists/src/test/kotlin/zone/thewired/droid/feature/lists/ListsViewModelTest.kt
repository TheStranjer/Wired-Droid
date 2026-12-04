package zone.thewired.droid.feature.lists

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import kotlinx.coroutines.CompletableDeferred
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
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineList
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

@OptIn(ExperimentalCoroutinesApi::class)
class ListsViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key)
    private val friends = TimelineList("7", "friends")
    private val music = TimelineList("8", "music")

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.lists.lists = { Outcome.Success(listOf(friends, music)) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(
        sessions: SessionProvider = SessionProvider { session },
        log: LogSink = diagnostics.log,
    ) = ListsViewModel(account = key.storageKey, sessions = sessions, log = log)

    /** A view model whose first load is over. */
    private fun TestScope.loaded(log: LogSink = diagnostics.log): ListsViewModel {
        val viewModel = newViewModel(log = log)
        runCurrent()
        return viewModel
    }

    @Test
    fun `loads the lists`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertTrue(viewModel.state.value.isLoading)
            runCurrent()
            assertEquals(ListsUiState(isLoading = false, lists = listOf(friends, music)), viewModel.state.value)
        }

    @Test
    fun `shows a load failure`() =
        runTest(dispatcher) {
            session.lists.lists = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = loaded()
            assertEquals(ListsUiState(isLoading = false, error = SessionError.NotFound), viewModel.state.value)
        }

    @Test
    fun `a missing session is unauthorized`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            runCurrent()
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isLoading)
            assertTrue(session.lists.calls.isEmpty())
        }

    @Test
    fun `refresh loads again`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            session.lists.lists = { Outcome.Success(listOf(music)) }
            viewModel.refresh()
            assertTrue(viewModel.state.value.isLoading)
            runCurrent()
            assertEquals(listOf(music), viewModel.state.value.lists)
            assertEquals(listOf("lists", "lists"), session.lists.calls)
        }

    @Test
    fun `creates a list from the typed title and clears it`() =
        runTest(dispatcher) {
            session.lists.lists = { Outcome.Success(listOf(music)) }
            val answer = CompletableDeferred<Outcome<TimelineList>>()
            session.lists.create = { answer.await() }
            val viewModel = loaded()
            viewModel.newTitle.setTextAndPlaceCursorAtEnd("  friends ")
            viewModel.create()
            runCurrent()
            assertTrue(viewModel.state.value.isWorking)
            answer.complete(Outcome.Success(friends))
            runCurrent()
            assertFalse(viewModel.state.value.isWorking)
            assertEquals(listOf(music, friends), viewModel.state.value.lists)
            assertEquals("create friends", session.lists.calls.last())
            assertEquals("", viewModel.newTitle.text.toString())
        }

    @Test
    fun `ignores a blank title`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            viewModel.newTitle.setTextAndPlaceCursorAtEnd("   ")
            viewModel.create()
            runCurrent()
            assertEquals(listOf("lists"), session.lists.calls)
            assertFalse(viewModel.state.value.isWorking)
        }

    @Test
    fun `keeps the title when creating fails`() =
        runTest(dispatcher) {
            session.lists.create = { Outcome.Failure(SessionError.Forbidden) }
            val viewModel = loaded()
            viewModel.newTitle.setTextAndPlaceCursorAtEnd("pals")
            viewModel.create()
            runCurrent()
            assertEquals("pals", viewModel.newTitle.text.toString())
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isWorking)
        }

    @Test
    fun `stays working until every change has an answer`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<Unit>>()
            session.lists.delete = { id -> if (id == "7") answer.await() else Outcome.Success(Unit) }
            val viewModel = loaded()
            viewModel.delete("7")
            viewModel.delete("8")
            runCurrent()
            assertTrue(viewModel.state.value.isWorking)
            answer.complete(Outcome.Success(Unit))
            runCurrent()
            assertFalse(viewModel.state.value.isWorking)
        }

    @Test
    fun `renames a list`() =
        runTest(dispatcher) {
            val pals = TimelineList("7", "Pals")
            session.lists.rename = { _, _ -> Outcome.Success(pals) }
            val viewModel = loaded()
            viewModel.rename("7", " pals ")
            runCurrent()
            assertEquals(listOf(pals, music), viewModel.state.value.lists)
            assertEquals("rename 7 pals", session.lists.calls.last())
        }

    @Test
    fun `ignores a blank new title`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            viewModel.rename("7", "  ")
            runCurrent()
            assertEquals(listOf("lists"), session.lists.calls)
        }

    @Test
    fun `shows a rename failure`() =
        runTest(dispatcher) {
            session.lists.rename = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = loaded()
            viewModel.rename("7", "pals")
            runCurrent()
            assertEquals(listOf(friends, music), viewModel.state.value.lists)
            assertEquals(SessionError.NotFound, viewModel.state.value.error)
        }

    @Test
    fun `deletes a list`() =
        runTest(dispatcher) {
            session.lists.delete = { Outcome.Success(Unit) }
            val viewModel = loaded()
            viewModel.delete("7")
            assertEquals(listOf(music), viewModel.state.value.lists)
            runCurrent()
            assertEquals(listOf(music), viewModel.state.value.lists)
            assertEquals("delete 7", session.lists.calls.last())
        }

    @Test
    fun `puts a list back when deleting fails`() =
        runTest(dispatcher) {
            session.lists.delete = { Outcome.Failure(SessionError.Forbidden) }
            val viewModel = loaded()
            viewModel.delete("7")
            runCurrent()
            assertEquals(listOf(friends, music), viewModel.state.value.lists)
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
        }

    @Test
    fun `does not double a list a load brought back before the delete failed`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<Unit>>()
            session.lists.delete = { answer.await() }
            val viewModel = loaded()
            viewModel.delete("7")
            viewModel.refresh()
            runCurrent()
            answer.complete(Outcome.Failure(SessionError.Forbidden))
            runCurrent()
            assertEquals(listOf(friends, music), viewModel.state.value.lists)
        }

    @Test
    fun `dismisses the error`() =
        runTest(dispatcher) {
            session.lists.lists = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = loaded()
            viewModel.dismissError()
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `leaves breadcrumbs without titles`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            session.lists.create = { Outcome.Success(TimelineList("9", "secret")) }
            session.lists.rename = { _, _ -> Outcome.Success(TimelineList("7", "secret")) }
            session.lists.delete = { Outcome.Success(Unit) }
            val viewModel = loaded(log = LogSink { _, _, message -> lines += message })
            viewModel.newTitle.setTextAndPlaceCursorAtEnd("secret")
            viewModel.create()
            runCurrent()
            viewModel.rename("7", "secret")
            runCurrent()
            viewModel.delete("8")
            runCurrent()
            assertEquals(
                listOf(
                    "load requested",
                    "lists arrived: 2",
                    "create requested",
                    "created: 9",
                    "rename requested: 7",
                    "renamed: 7",
                    "delete requested: 8",
                    "deleted: 8",
                ),
                lines,
            )
        }
}
