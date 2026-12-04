package zone.thewired.droid.feature.settings.filters

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.ContentFilter
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class FiltersViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key, Capabilities(setOf(Capability.FilterGroups)))
    private val filters = listOf(filter("12"), filter("13"))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.filters.filters = { Outcome.Success(filters) }
        session.filters.delete = { Outcome.Success(Unit) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun filter(id: String) =
        ContentFilter(
            id = id,
            title = "filter $id",
            contexts = setOf(FilterContext.Home),
            action = FilterAction.Warn,
            keywords = emptyList(),
            expiresAt = null,
        )

    private fun newViewModel(sessions: SessionProvider = SessionProvider { session }) =
        FiltersViewModel(account = key.storageKey, sessions = sessions, log = diagnostics.log)

    @Test
    fun `loads the filters`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(FiltersUiState(), viewModel.state.value)
            runCurrent()
            assertEquals(
                FiltersUiState(isLoading = false, filters = filters, hasFilterGroups = true),
                viewModel.state.value,
            )
        }

    @Test
    fun `says when the server has no filter groups`() =
        runTest(dispatcher) {
            val plain = FakeAccountSession(key, Capabilities.NONE)
            plain.filters.filters = { Outcome.Success(filters) }
            val viewModel = newViewModel(SessionProvider { plain })
            runCurrent()
            assertFalse(viewModel.state.value.hasFilterGroups)
        }

    @Test
    fun `shows a load failure`() =
        runTest(dispatcher) {
            session.filters.filters = { Outcome.Failure(SessionError.Network("down")) }
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(SessionError.Network("down"), viewModel.state.value.error)
            assertFalse(viewModel.state.value.isLoading)
        }

    @Test
    fun `a missing session is unauthorized`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(SessionProvider { null })
            runCurrent()
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            viewModel.delete("12")
            runCurrent()
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
        }

    @Test
    fun `refresh loads again`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.refresh()
            runCurrent()
            assertEquals(listOf("filters", "filters"), session.filters.calls)
            assertFalse(viewModel.state.value.isLoading)
        }

    @Test
    fun `deletes a filter`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.delete("12")
            assertEquals(listOf(filter("13")), viewModel.state.value.filters)
            runCurrent()
            assertEquals(listOf(filter("13")), viewModel.state.value.filters)
            assertNull(viewModel.state.value.error)
            assertEquals("delete 12", session.filters.calls.last())
        }

    @Test
    fun `puts a filter back when the delete fails`() =
        runTest(dispatcher) {
            session.filters.delete = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.delete("12")
            runCurrent()
            assertEquals(filters, viewModel.state.value.filters)
            assertEquals(SessionError.NotFound, viewModel.state.value.error)
        }

    @Test
    fun `dismisses the error`() =
        runTest(dispatcher) {
            session.filters.filters = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.dismissError()
            assertNull(viewModel.state.value.error)
        }
}
