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
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.nowplaying.PlayerMode
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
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
    private val recovery =
        AutoScrobbleTestDoubles.FakeListenerRecovery().apply { next = ListenerStatus.NotGranted }

    private val checks = AutoScrobbleTestDoubles.FakeStayRunningChecks()
    private val keeper = AutoScrobbleTestDoubles.FakeKeepListening(repository)

    /** The names the apps go by; an app not here goes by its package name. */
    private val names =
        mapOf(
            "com.spotify.music" to "Spotify",
            "org.schabi.newpipe" to "NewPipe",
            "org.telegram.messenger" to "Telegram",
        )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** The row of [account], shown as [handle], while it takes no listens. */
    private fun offRow(
        account: StoredAccount,
        handle: String,
    ): AccountRow = AccountRow(key = account.key.storageKey, handle = handle, isOn = false, players = emptySet())

    /** A view model whose state is collected, as the screen would. */
    private fun TestScope.subscribed(): AutoScrobbleSettingsViewModel {
        val viewModel =
            AutoScrobbleSettingsViewModel(
                repository = repository,
                accounts = accounts,
                recovery = recovery,
                log = diagnostics.log,
                labels = { names[it] ?: it },
                checks = checks,
                keeper = keeper,
            )
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun `shows the stored settings`() =
        runTest(dispatcher) {
            recovery.next = ListenerStatus.Running
            repository.settings.value =
                AutoScrobbleSettings(
                    optIn = AutoScrobbleOptIn.On,
                    isPriorityBypassed = true,
                    visibility = Visibility.Unlisted,
                )

            val expected =
                AutoScrobbleSettingsUiState(
                    isEnabled = true,
                    listener = ListenerStatus.Running,
                    isPriorityBypassed = true,
                    visibility = Visibility.Unlisted,
                    accounts = listOf(offRow(first, "@user1@example.social")),
                )
            val viewModel = subscribed()
            viewModel.recheck()
            runCurrent()

            assertEquals(expected, viewModel.state.value)
        }

    @Test
    fun `re-check reads whether the app may stay alive`() =
        runTest(dispatcher) {
            val viewModel = subscribed()
            checks.isExempt = true
            checks.hasPage = true

            viewModel.recheck()
            runCurrent()

            assertTrue(viewModel.state.value.isBatteryExempt)
            assertTrue(viewModel.state.value.hasAutostartPage)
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
            assertEquals(listOf(AutoScrobbleOptIn.Off), keeper.syncs.map { it.optIn })
        }

    @Test
    fun `stores keep listening before syncing the service`() =
        runTest(dispatcher) {
            val viewModel = subscribed()

            viewModel.setKeptListening(isKept = true)
            runCurrent()

            assertTrue(repository.settings.value.isKeptListening)
            assertTrue(viewModel.state.value.isKeptListening)
            assertEquals(listOf(true), keeper.syncs.map { it.isKeptListening })
        }

    @Test
    fun `follows the listener's status`() =
        runTest(dispatcher) {
            val viewModel = subscribed()
            assertNull(viewModel.state.value.listener)

            ListenerStatus.entries.forEach { listener ->
                recovery.status.value = listener
                runCurrent()

                assertEquals(listener, viewModel.state.value.listener)
            }
            assertEquals(0, recovery.rechecks)
        }

    @Test
    fun `re-checks the listener`() =
        runTest(dispatcher) {
            val viewModel = subscribed()
            recovery.next = ListenerStatus.Stopped

            viewModel.recheck()
            runCurrent()

            assertEquals(1, recovery.rechecks)
            assertEquals(ListenerStatus.Stopped, viewModel.state.value.listener)
            assertTrue(diagnostics.log.entries.any { it.message == "re-check: Stopped" })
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

    @Test
    fun `lists seen players by name, without ignored ones`() =
        runTest(dispatcher) {
            repository.settings.value =
                AutoScrobbleSettings(
                    seenPlayers = setOf("org.telegram.messenger", "com.spotify.music", "org.schabi.newpipe"),
                )

            val expected =
                listOf(
                    PlayerRow("org.schabi.newpipe", "NewPipe", PlayerMode.Ask),
                    PlayerRow("com.spotify.music", "Spotify", PlayerMode.Always),
                )
            assertEquals(expected, subscribed().state.value.players)
        }

    @Test
    fun `lists accounts with their lists`() =
        runTest(dispatcher) {
            accounts.accounts.value = listOf(first, second)
            val players = setOf("com.spotify.music")
            repository.settings.value =
                AutoScrobbleSettings(
                    accountPlayers = mapOf(first.key.storageKey to players),
                    accountNamedPlayers = mapOf(first.key.storageKey to players),
                )

            val expected =
                listOf(
                    offRow(first, "@user1@example.social")
                        .copy(isOn = true, players = players, namedPlayers = players),
                    offRow(second, "@user2@example.social"),
                )
            assertEquals(expected, subscribed().state.value.accounts)
        }

    @Test
    fun `turning an app on adds it to accounts that are on`() =
        runTest(dispatcher) {
            val lists =
                mapOf(
                    first.key.storageKey to setOf("com.spotify.music"),
                    second.key.storageKey to emptySet(),
                )
            repository.settings.value = AutoScrobbleSettings(accountPlayers = lists)
            val viewModel = subscribed()

            viewModel.setPlayerMode("de.danoeh.antennapod", PlayerMode.Ask)
            runCurrent()

            val added = lists.mapValues { (_, players) -> players + "de.danoeh.antennapod" }
            assertEquals(added, repository.settings.value.accountPlayers)
            assertEquals(mapOf("de.danoeh.antennapod" to PlayerMode.Ask), repository.settings.value.playerModes)
            assertTrue(diagnostics.log.entries.any { it.message == "mode de.danoeh.antennapod=Ask" })

            viewModel.setPlayerMode("com.spotify.music", PlayerMode.Ask)
            runCurrent()

            assertEquals(added, repository.settings.value.accountPlayers)
        }

    @Test
    fun `turning an app off keeps the lists`() =
        runTest(dispatcher) {
            val lists = mapOf(first.key.storageKey to setOf("com.spotify.music"))
            repository.settings.value = AutoScrobbleSettings(accountPlayers = lists)

            subscribed().setPlayerMode("com.spotify.music", PlayerMode.Never)
            runCurrent()

            assertEquals(lists, repository.settings.value.accountPlayers)
            assertEquals(mapOf("com.spotify.music" to PlayerMode.Never), repository.settings.value.playerModes)
        }

    @Test
    fun `turning an account on gives it the defaults and opts in`() =
        runTest(dispatcher) {
            subscribed().setAccountOn(first.key.storageKey, isOn = true)
            runCurrent()

            val expected = mapOf(first.key.storageKey to AutoScrobbleSettings().defaultPlayers())
            assertEquals(expected, repository.settings.value.accountPlayers)
            assertEquals(AutoScrobbleOptIn.On, repository.settings.value.optIn)
            assertTrue(diagnostics.log.entries.any { it.message == "account on=true" })
        }

    @Test
    fun `turning an account off removes its list`() =
        runTest(dispatcher) {
            val kept = second.key.storageKey to setOf("com.spotify.music")
            repository.settings.value =
                AutoScrobbleSettings(accountPlayers = mapOf(first.key.storageKey to emptySet(), kept))

            subscribed().setAccountOn(first.key.storageKey, isOn = false)
            runCurrent()

            assertEquals(mapOf(kept), repository.settings.value.accountPlayers)
        }

    @Test
    fun `allows and disallows a player for an account`() =
        runTest(dispatcher) {
            val key = first.key.storageKey
            repository.settings.value = AutoScrobbleSettings(accountPlayers = mapOf(key to emptySet()))
            val viewModel = subscribed()

            viewModel.setAccountPlayer(key, "com.spotify.music", isAllowed = true)
            runCurrent()

            assertEquals(mapOf(key to setOf("com.spotify.music")), repository.settings.value.accountPlayers)

            viewModel.setAccountPlayer(key, "com.spotify.music", isAllowed = false)
            runCurrent()

            assertEquals(mapOf(key to emptySet<String>()), repository.settings.value.accountPlayers)
            assertTrue(
                diagnostics.log.entries.any { it.message == "account player com.spotify.music allowed=false" },
            )
        }

    @Test
    fun `stores whether an app's name is sent`() =
        runTest(dispatcher) {
            val key = first.key.storageKey
            repository.settings.value =
                AutoScrobbleSettings(accountPlayers = mapOf(key to setOf("com.spotify.music")))
            val viewModel = subscribed()

            viewModel.setAccountPlayerNamed(key, "com.spotify.music", isNamed = true)
            runCurrent()

            assertEquals(mapOf(key to setOf("com.spotify.music")), repository.settings.value.accountNamedPlayers)
            assertTrue(
                diagnostics.log.entries.any { it.message == "account player com.spotify.music named=true" },
            )
        }

    @Test
    fun `leaves an account that is off alone`() =
        runTest(dispatcher) {
            subscribed().setAccountPlayer(first.key.storageKey, "com.spotify.music", isAllowed = true)
            runCurrent()

            assertEquals(AutoScrobbleSettings(), repository.settings.value)
        }
}
