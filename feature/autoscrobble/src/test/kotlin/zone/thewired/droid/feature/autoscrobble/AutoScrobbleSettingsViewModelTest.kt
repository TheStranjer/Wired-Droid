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
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the settings screen's view model shows and stores. */
@OptIn(ExperimentalCoroutinesApi::class)
class AutoScrobbleSettingsViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val repository = AutoScrobbleTestDoubles.FakeAutoScrobbleRepository(AutoScrobbleSettings())
    private val first = AutoScrobbleTestDoubles.account("1")
    private val second = AutoScrobbleTestDoubles.account("2")
    private val accounts = AutoScrobbleTestDoubles.FakeAccountRepository(listOf(first))
    private var isAccessGranted = false

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model whose state is collected, as the screen would. */
    private fun TestScope.subscribed(): AutoScrobbleSettingsViewModel {
        val viewModel =
            AutoScrobbleSettingsViewModel(
                repository = repository,
                accounts = accounts,
                access = { isAccessGranted },
                log = diagnostics.log,
            )
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun `shows the stored settings`() =
        runTest(dispatcher) {
            isAccessGranted = true
            repository.settings.value =
                AutoScrobbleSettings(
                    optIn = AutoScrobbleOptIn.On,
                    isPriorityBypassed = true,
                    visibility = Visibility.Unlisted,
                )

            val expected =
                AutoScrobbleSettingsUiState(
                    isEnabled = true,
                    hasAccess = true,
                    isPriorityBypassed = true,
                    visibility = Visibility.Unlisted,
                )
            assertEquals(expected, subscribed().state.value)
        }

    @Test
    fun `turning on with one account gives it the defaults`() =
        runTest(dispatcher) {
            val viewModel = subscribed()

            viewModel.setEnabled(isEnabled = true)
            runCurrent()

            val expected = mapOf(first.key.storageKey to AutoScrobbleSettings().defaultPlayers())
            assertEquals(expected, repository.settings.value.accountPlayers)
            assertTrue(viewModel.state.value.isEnabled)
            assertTrue(diagnostics.log.entries.any { it.message == "enabled=true, accounts=1" })
        }

    @Test
    fun `turning on with two accounts only opts in`() =
        runTest(dispatcher) {
            accounts.accounts.value = listOf(first, second)

            subscribed().setEnabled(isEnabled = true)
            runCurrent()

            assertEquals(AutoScrobbleSettings(optIn = AutoScrobbleOptIn.On), repository.settings.value)
        }

    @Test
    fun `turning on keeps existing account lists`() =
        runTest(dispatcher) {
            val lists = mapOf(second.key.storageKey to setOf("com.spotify.music"))
            repository.settings.value = AutoScrobbleSettings(accountPlayers = lists)

            subscribed().setEnabled(isEnabled = true)
            runCurrent()

            assertEquals(AutoScrobbleOptIn.On, repository.settings.value.optIn)
            assertEquals(lists, repository.settings.value.accountPlayers)
        }

    @Test
    fun `turns off`() =
        runTest(dispatcher) {
            repository.settings.value = AutoScrobbleSettings(optIn = AutoScrobbleOptIn.On)

            subscribed().setEnabled(isEnabled = false)
            runCurrent()

            assertEquals(AutoScrobbleOptIn.Off, repository.settings.value.optIn)
        }

    @Test
    fun `refreshes access`() =
        runTest(dispatcher) {
            val viewModel = subscribed()
            isAccessGranted = true

            viewModel.refreshAccess()
            runCurrent()

            assertTrue(viewModel.state.value.hasAccess)
            assertTrue(diagnostics.log.entries.any { it.message == "access=true" })
        }

    @Test
    fun `stores bypass and visibility`() =
        runTest(dispatcher) {
            val viewModel = subscribed()

            viewModel.setPriorityBypassed(isBypassed = true)
            viewModel.setVisibility(Visibility.Direct)
            runCurrent()

            val expected = AutoScrobbleSettings(isPriorityBypassed = true, visibility = Visibility.Direct)
            assertEquals(expected, repository.settings.value)
        }
}
