package zone.thewired.droid.feature.compose

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.FakeDraftStore
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/** Listing and deleting kept drafts, through the view model. */
@OptIn(ExperimentalCoroutinesApi::class)
class DraftsViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey().storageKey
    private val store = FakeDraftStore()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        store.kept.value = mapOf(key to listOf(keptDraft("reply:7"), keptDraft("new")))
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(account: String = key) =
        DraftsViewModel(
            account = account,
            drafts = store,
            accounts = ComposeTestDoubles.FakeAccountRepository(listOf(account())),
            log = diagnostics.log,
        )

    private fun DraftsViewModel.contexts(): List<String> = state.value.drafts.map { it.context }

    @Test
    fun `lists the drafts newest first and stops loading`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(DraftsUiState(), viewModel.state.value)
            advanceUntilIdle()
            assertEquals(listOf("reply:7", "new"), viewModel.contexts())
            assertFalse(viewModel.state.value.isLoading)
        }

    @Test
    fun `shows the account handle`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val malformed = newViewModel(account = "nonsense")
            advanceUntilIdle()
            assertEquals(account().handle.toString(), viewModel.state.value.accountHandle)
            assertNull(malformed.state.value.accountHandle)
        }

    @Test
    fun `asking to delete waits for a yes`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            advanceUntilIdle()
            viewModel.askDelete("new")
            advanceUntilIdle()
            assertEquals("new", viewModel.state.value.pendingDelete)
            assertEquals(emptyList(), store.calls)
        }

    @Test
    fun `confirming deletes the draft and the list follows`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            advanceUntilIdle()
            viewModel.askDelete("new")
            viewModel.confirmDelete()
            advanceUntilIdle()
            assertNull(viewModel.state.value.pendingDelete)
            assertEquals(listOf("delete new"), store.calls)
            assertEquals(listOf("reply:7"), viewModel.contexts())
        }

    @Test
    fun `cancelling keeps the draft`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            advanceUntilIdle()
            viewModel.askDelete("new")
            viewModel.cancelDelete()
            advanceUntilIdle()
            assertNull(viewModel.state.value.pendingDelete)
            assertEquals(emptyList(), store.calls)
            assertEquals(listOf("reply:7", "new"), viewModel.contexts())
        }

    @Test
    fun `confirming without a pending delete does nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            advanceUntilIdle()
            viewModel.confirmDelete()
            advanceUntilIdle()
            assertEquals(emptyList(), store.calls)
        }
}
