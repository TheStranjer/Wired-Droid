package zone.thewired.droid.shell

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import zone.thewired.droid.TestDoubles.FakeAccountRepository
import zone.thewired.droid.TestDoubles.FakeSettingsRepository
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.designsystem.theme.ThemeName
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ShellViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val alice = account("1")
    private val bob = account("2")
    private val accounts = FakeAccountRepository(listOf(alice, bob))
    private val settings = FakeSettingsRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Starts collecting the view model's state, as a screen would, and lets the first values arrive. */
    private fun TestScope.subscribe(viewModel: ShellViewModel) {
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
    }

    @Test
    fun `is loading with the default theme until the first values arrive`() =
        runTest(dispatcher) {
            val viewModel = ShellViewModel(accounts, settings)
            assertTrue(viewModel.state.value.isLoading)
            assertEquals(ThemeName.Wired, viewModel.state.value.themeName)
            assertTrue(
                viewModel.state.value.accounts
                    .isEmpty(),
            )
            assertNull(viewModel.state.value.active)
        }

    @Test
    fun `combines the accounts, the active account and the theme`() =
        runTest(dispatcher) {
            accounts.activeAccount.value = bob
            settings.current.value = AppSettings(themeId = "lain")
            val viewModel = ShellViewModel(accounts, settings)
            subscribe(viewModel)
            assertEquals(
                ShellUiState(
                    themeName = ThemeName.Lain,
                    accounts = listOf(alice, bob),
                    active = bob,
                    isLoading = false,
                ),
                viewModel.state.value,
            )
        }

    @Test
    fun `follows the active account`() =
        runTest(dispatcher) {
            val viewModel = ShellViewModel(accounts, settings)
            subscribe(viewModel)
            assertEquals(alice, viewModel.state.value.active)
            accounts.activeAccount.value = null
            runCurrent()
            assertNull(viewModel.state.value.active)
        }

    @Test
    fun `maps every theme id and falls back to the default for an unknown one`() =
        runTest(dispatcher) {
            val viewModel = ShellViewModel(accounts, settings)
            subscribe(viewModel)
            val expected =
                mapOf(
                    "wired" to ThemeName.Wired,
                    "lain" to ThemeName.Lain,
                    "bnet" to ThemeName.Bnet,
                    "no-such-theme" to ThemeName.Wired,
                    "" to ThemeName.Wired,
                )
            expected.forEach { (id, theme) ->
                settings.current.value = AppSettings(themeId = id)
                runCurrent()
                assertEquals(theme, viewModel.state.value.themeName, "theme id '$id'")
            }
        }

    @Test
    fun `switching to an account makes it active`() =
        runTest(dispatcher) {
            val viewModel = ShellViewModel(accounts, settings)
            viewModel.switchTo(bob.key)
            runCurrent()
            assertEquals(listOf(bob.key), accounts.activated)
        }

    @Test
    fun `signing out removes the account`() =
        runTest(dispatcher) {
            val viewModel = ShellViewModel(accounts, settings)
            viewModel.signOut(alice.key)
            runCurrent()
            assertEquals(listOf(alice.key), accounts.removed)
        }
}
