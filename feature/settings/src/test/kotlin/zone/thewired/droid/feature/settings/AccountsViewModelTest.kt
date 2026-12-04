package zone.thewired.droid.feature.settings

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.feature.settings.SettingsTestDoubles.FakeAccountRepository
import zone.thewired.droid.feature.settings.SettingsTestDoubles.account
import zone.thewired.droid.feature.settings.SettingsTestDoubles.signOuts
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AccountsViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val first = account("1")
    private val second = account("2")
    private val accounts = FakeAccountRepository(listOf(first, second))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(): AccountsViewModel {
        val viewModel =
            AccountsViewModel(
                accounts = accounts,
                signOuts = signOuts(accounts = accounts, scope = backgroundScope, log = diagnostics.log),
                log = diagnostics.log,
            )
        runCurrent()
        return viewModel
    }

    private fun breadcrumbs(): List<String> = diagnostics.log.entries.map { it.message }

    @Test
    fun `lists the accounts and the active one`() =
        runTest(dispatcher) {
            assertEquals(AccountsUiState(listOf(first, second), first.key), viewModel().state.value)
        }

    @Test
    fun `switches the active account`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.switchTo(second.key)
            runCurrent()
            assertEquals(second.key, viewModel.state.value.activeKey)
            assertTrue("switch requested: https://example.social" in breadcrumbs())
        }

    @Test
    fun `signs an account out`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.signOut(second.key)
            runCurrent()
            assertEquals(listOf(first), viewModel.state.value.accounts)
            assertTrue("sign out requested: https://example.social" in breadcrumbs())
        }
}
