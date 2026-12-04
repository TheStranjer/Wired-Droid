package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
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
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** When the auto-scrobble offer shows, and what each answer stores. */
@OptIn(ExperimentalCoroutinesApi::class)
class AutoScrobbleOfferViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val repository = AutoScrobbleTestDoubles.FakeAutoScrobbleRepository(AutoScrobbleSettings())
    private val first = AutoScrobbleTestDoubles.account("1")
    private val second = AutoScrobbleTestDoubles.account("2")
    private val accounts = AutoScrobbleTestDoubles.FakeAccountRepository(listOf(first))

    /** Every time the view model asked for the settings. */
    private val opened = mutableListOf<Unit>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model whose state and events are collected, as the screen would. */
    private fun TestScope.subscribed(): AutoScrobbleOfferViewModel {
        val viewModel =
            AutoScrobbleOfferViewModel(repository = repository, accounts = accounts, log = diagnostics.log)
        backgroundScope.launch { viewModel.state.collect {} }
        backgroundScope.launch { viewModel.openSettings.toList(opened) }
        runCurrent()
        return viewModel
    }

    /** Whether a breadcrumb reading [message] was written. */
    private fun isLogged(message: String): Boolean = diagnostics.log.entries.any { it.message == message }

    @Test
    fun `shows while undecided with an account`() =
        runTest(dispatcher) {
            val viewModel = subscribed()
            assertTrue(viewModel.state.value.isShown)
            val choice = AccountChoice(key = first.key.storageKey, handle = "@user1@example.social", isChosen = false)
            assertEquals(listOf(choice), viewModel.state.value.accounts)

            repository.settings.value = AutoScrobbleSettings(optIn = AutoScrobbleOptIn.On)
            runCurrent()
            assertFalse(viewModel.state.value.isShown)

            repository.settings.value = AutoScrobbleSettings(optIn = AutoScrobbleOptIn.Off)
            runCurrent()
            assertFalse(viewModel.state.value.isShown)

            repository.settings.value = AutoScrobbleSettings()
            accounts.accounts.value = emptyList()
            runCurrent()
            assertFalse(viewModel.state.value.isShown)
        }

    @Test
    fun `accepting with one account turns it on for that account and opens settings`() =
        runTest(dispatcher) {
            subscribed().accept()
            runCurrent()

            assertEquals(AutoScrobbleOptIn.On, repository.settings.value.optIn)
            val expected = mapOf(first.key.storageKey to AutoScrobbleSettings().defaultPlayers())
            assertEquals(expected, repository.settings.value.accountPlayers)
            assertEquals(1, opened.size)
            assertTrue(isLogged("accepted, accounts=1"))
        }

    @Test
    fun `accepting with two accounts asks which`() =
        runTest(dispatcher) {
            accounts.accounts.value = listOf(first, second)
            val viewModel = subscribed()

            viewModel.accept()
            runCurrent()

            assertTrue(viewModel.state.value.isChoosingAccounts)
            assertEquals(AutoScrobbleSettings(), repository.settings.value)
            assertTrue(opened.isEmpty())
            assertTrue(isLogged("choosing among 2"))
        }

    @Test
    fun `choosing accounts turns them on`() =
        runTest(dispatcher) {
            accounts.accounts.value = listOf(first, second)
            val viewModel = subscribed()
            viewModel.accept()
            runCurrent()

            viewModel.toggle(second.key.storageKey)
            runCurrent()
            assertEquals(
                listOf(false, true),
                viewModel.state.value.accounts
                    .map { it.isChosen },
            )

            viewModel.confirmAccounts()
            runCurrent()

            assertEquals(AutoScrobbleOptIn.On, repository.settings.value.optIn)
            assertEquals(setOf(second.key.storageKey), repository.settings.value.accountPlayers.keys)
            assertEquals(1, opened.size)
        }

    @Test
    fun `does nothing without a chosen account`() =
        runTest(dispatcher) {
            accounts.accounts.value = listOf(first, second)

            subscribed().confirmAccounts()
            runCurrent()

            assertEquals(AutoScrobbleSettings(), repository.settings.value)
            assertTrue(opened.isEmpty())
        }

    @Test
    fun `toggle twice unticks and back returns to the question`() =
        runTest(dispatcher) {
            accounts.accounts.value = listOf(first, second)
            val viewModel = subscribed()
            viewModel.accept()
            runCurrent()

            viewModel.toggle(first.key.storageKey)
            viewModel.toggle(first.key.storageKey)
            runCurrent()
            assertTrue(
                viewModel.state.value.accounts
                    .none { it.isChosen },
            )

            viewModel.back()
            runCurrent()
            assertFalse(viewModel.state.value.isChoosingAccounts)
        }

    @Test
    fun `declining turns it off`() =
        runTest(dispatcher) {
            val viewModel = subscribed()

            viewModel.decline()
            runCurrent()

            assertEquals(AutoScrobbleOptIn.Off, repository.settings.value.optIn)
            assertFalse(viewModel.state.value.isShown)
            assertTrue(opened.isEmpty())
            assertTrue(isLogged("declined"))
        }

    @Test
    fun `back on the question puts the offer off`() =
        runTest(dispatcher) {
            val viewModel = subscribed()

            viewModel.dismiss()
            runCurrent()

            assertFalse(viewModel.state.value.isShown)
            assertEquals(AutoScrobbleOptIn.Undecided, repository.settings.value.optIn)
            assertTrue(isLogged("put off"))
        }

    @Test
    fun `back on the account choice goes back to the question`() =
        runTest(dispatcher) {
            accounts.accounts.value = listOf(first, second)
            val viewModel = subscribed()
            viewModel.accept()
            runCurrent()
            assertTrue(viewModel.state.value.isChoosingAccounts)

            viewModel.dismiss()
            runCurrent()

            assertFalse(viewModel.state.value.isChoosingAccounts)
            assertTrue(viewModel.state.value.isShown)
        }
}
