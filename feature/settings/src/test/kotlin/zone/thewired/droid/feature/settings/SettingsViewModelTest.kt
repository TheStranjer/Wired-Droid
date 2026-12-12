package zone.thewired.droid.feature.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.ListenAgeUnit
import zone.thewired.droid.core.datastore.listenMaxAge
import zone.thewired.droid.core.logging.LogBuffer
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.push.PushStatus
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.update.InstallFailure
import zone.thewired.droid.core.update.LookupFailure
import zone.thewired.droid.core.update.UpdateCoordinator
import zone.thewired.droid.core.update.UpdateStatus
import zone.thewired.droid.feature.settings.SettingsTestDoubles.FakeAccountRepository
import zone.thewired.droid.feature.settings.SettingsTestDoubles.FakePushSwitch
import zone.thewired.droid.feature.settings.SettingsTestDoubles.FakeSettingsRepository
import zone.thewired.droid.feature.settings.SettingsTestDoubles.account
import zone.thewired.droid.feature.settings.SettingsTestDoubles.device
import zone.thewired.droid.feature.settings.SettingsTestDoubles.releaseRoutes
import zone.thewired.droid.feature.settings.SettingsTestDoubles.updateCoordinator
import java.io.ByteArrayOutputStream
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeSettingsRepository()
    private val accounts = FakeAccountRepository()
    private val push = FakePushSwitch()
    private val logBuffer = LogBuffer(capacity = 10, clock = FixedClock)

    private val updaterScope = CoroutineScope(SupervisorJob() + dispatcher)

    @get:Rule
    val diagnostics = FailureDiagnostics()

    @get:Rule
    val folder = TemporaryFolder()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        updaterScope.cancel()
        Dispatchers.resetMain()
    }

    private fun updater(routes: Map<String, String> = emptyMap()): UpdateCoordinator =
        updateCoordinator(
            settings = repository,
            scope = updaterScope,
            log = diagnostics.log,
            directory = folder.root,
            routes = routes,
        )

    private fun viewModel(updates: UpdateCoordinator = updater()): SettingsViewModel =
        SettingsViewModel(
            repository = repository,
            logBuffer = logBuffer,
            accounts = accounts,
            deviceInfo = device,
            push = push,
            clock = FixedClock,
            updates = updates,
        )

    /** Starts collecting the view model's settings, as a screen would, and lets the first value arrive. */
    private fun TestScope.subscribe(viewModel: SettingsViewModel) {
        backgroundScope.launch { viewModel.settings.collect {} }
        runCurrent()
    }

    @Test
    fun `starts with the default settings`() =
        runTest(dispatcher) {
            assertEquals(AppSettings(), viewModel().settings.value)
        }

    @Test
    fun `follows the stored settings`() =
        runTest(dispatcher) {
            repository.current.value = AppSettings(themeId = "lain", areAvatarsShown = false)
            val viewModel = viewModel()
            subscribe(viewModel)
            assertEquals(AppSettings(themeId = "lain", areAvatarsShown = false), viewModel.settings.value)
        }

    @Test
    fun `selecting a theme stores its id`() =
        runTest(dispatcher) {
            viewModel().selectTheme("bnet")
            runCurrent()
            assertEquals("bnet", repository.current.value.themeId)
        }

    @Test
    fun `hides and shows avatars`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.setAvatarsShown(isShown = false)
            runCurrent()
            assertFalse(repository.current.value.areAvatarsShown)
            viewModel.setAvatarsShown(isShown = true)
            runCurrent()
            assertTrue(repository.current.value.areAvatarsShown)
        }

    @Test
    fun `hides and shows media`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.setMediaShown(isShown = false)
            runCurrent()
            assertFalse(repository.current.value.isMediaShown)
            viewModel.setMediaShown(isShown = true)
            runCurrent()
            assertTrue(repository.current.value.isMediaShown)
        }

    @Test
    fun `hides and shows listens`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.setListensShown(isShown = false)
            runCurrent()
            assertFalse(repository.current.value.areListensShown)
            viewModel.setListensShown(isShown = true)
            runCurrent()
            assertTrue(repository.current.value.areListensShown)
        }

    @Test
    fun `hides the listen source`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.setListenSourceShown(isShown = false)
            runCurrent()
            assertFalse(repository.current.value.isListenSourceShown)
        }

    @Test
    fun `sets the listen age and keeps it between 1 and 99`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.setListenMaxAge(30, ListenAgeUnit.Minutes)
            runCurrent()
            assertEquals(30.minutes, repository.current.value.listenMaxAge())
            viewModel.setListenMaxAge(0, ListenAgeUnit.Hours)
            runCurrent()
            assertEquals(1.hours, repository.current.value.listenMaxAge())
            viewModel.setListenMaxAge(500, ListenAgeUnit.Days)
            runCurrent()
            assertEquals(99.days, repository.current.value.listenMaxAge())
        }

    @Test
    fun `sets the text size and keeps it in range`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.setTextScalePercent(130)
            runCurrent()
            assertEquals(130, repository.current.value.textScalePercent)
            viewModel.setTextScalePercent(10)
            runCurrent()
            assertEquals(75, repository.current.value.textScalePercent)
            viewModel.setTextScalePercent(999)
            runCurrent()
            assertEquals(200, repository.current.value.textScalePercent)
            viewModel.setTextScalePercent(103)
            runCurrent()
            assertEquals(105, repository.current.value.textScalePercent)
        }

    @Test
    fun `changing one setting keeps the others`() =
        runTest(dispatcher) {
            repository.current.value = AppSettings(themeId = "lain", activeAccount = "a")
            val viewModel = viewModel()
            viewModel.setMediaShown(isShown = false)
            runCurrent()
            assertEquals(
                AppSettings(themeId = "lain", isMediaShown = false, activeAccount = "a"),
                repository.current.value,
            )
        }

    @Test
    fun `turning push on and off goes to the push switch`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.setPushEnabled(isEnabled = true)
            runCurrent()
            assertEquals(listOf("enable"), push.calls)
            viewModel.setPushEnabled(isEnabled = false)
            runCurrent()
            assertEquals(listOf("enable", "disable"), push.calls)
        }

    @Test
    fun `a granted permission turns push on and a refusal does not`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.onNotificationPermission(isGranted = false)
            runCurrent()
            assertEquals(emptyList(), push.calls)
            viewModel.onNotificationPermission(isGranted = true)
            runCurrent()
            assertEquals(listOf("enable"), push.calls)
        }

    @Test
    fun `the push status comes from the push switch`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            assertEquals(PushStatus.Off, viewModel.pushStatus.value)
            push.status.value = PushStatus.NoDistributor
            assertEquals(PushStatus.NoDistributor, viewModel.pushStatus.value)
        }

    @Test
    fun `switching the daily update check off is stored`() =
        runTest(dispatcher) {
            viewModel().setUpdateCheckEnabled(isEnabled = false)
            runCurrent()
            assertFalse(repository.current.value.isUpdateCheckEnabled)
        }

    @Test
    fun `the update status is the coordinator's`() =
        runTest(dispatcher) {
            val updates = updater()
            assertSame(updates.status, viewModel(updates).updateStatus)
        }

    @Test
    fun `checking for updates reports what GitHub answered`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.checkForUpdates()
            val status = viewModel.updateStatus.first { it is UpdateStatus.CheckFailed }
            assertEquals(UpdateStatus.CheckFailed(LookupFailure.Refused), status)
        }

    @Test
    fun `installing downloads the release that is out`() =
        runTest(dispatcher) {
            val viewModel = viewModel(updater(releaseRoutes))
            viewModel.checkForUpdates()
            viewModel.updateStatus.first { it is UpdateStatus.Available }
            viewModel.installUpdate()
            val status = viewModel.updateStatus.first { it is UpdateStatus.InstallFailed }
            assertEquals(InstallFailure.Refused, assertIs<UpdateStatus.InstallFailed>(status).reason)
        }

    @Test
    fun `diagnostics start with the device and list every account with its capabilities`() =
        runTest(dispatcher) {
            accounts.accounts.value =
                listOf(
                    account("1", setOf(Capability.Polls, Capability.Editing)),
                    account("2", setOf(Capability.Streaming)),
                )
            val lines = viewModel().diagnosticsText().lines()
            assertEquals("Wired Droid 0.1.0 · Android 15 · Google Pixel 9", lines[0])
            assertEquals("@user1@example.social · capabilities: Polls, Editing", lines[1])
            assertEquals("@user2@example.social · capabilities: Streaming", lines[2])
        }

    @Test
    fun `diagnostics without accounts or log entries are just the header`() =
        runTest(dispatcher) {
            assertEquals("Wired Droid 0.1.0 · Android 15 · Google Pixel 9\n", viewModel().diagnosticsText())
        }

    @Test
    fun `diagnostics end with the log entries, oldest first`() =
        runTest(dispatcher) {
            logBuffer.log(LogLevel.Info, "net", "GET /api/v1/timelines/home -> 200 in 12ms")
            logBuffer.log(LogLevel.Warn, "net", "GET /api/v1/notifications -> failed")
            val expected =
                listOf(
                    "Wired Droid 0.1.0 · Android 15 · Google Pixel 9",
                    "",
                    "2023-11-14T22:13:20Z INFO net: GET /api/v1/timelines/home -> 200 in 12ms",
                    "2023-11-14T22:13:20Z WARN net: GET /api/v1/notifications -> failed",
                )
            assertEquals(expected, viewModel().diagnosticsText().lines())
        }

    @Test
    fun `diagnostics never contain a secret`() =
        runTest(dispatcher) {
            logBuffer.log(LogLevel.Error, "auth", "refresh failed: https://example.social/?access_token=secret&x=1")
            val text = viewModel().diagnosticsText()
            assertFalse("secret" in text)
            assertTrue("[redacted]" in text)
        }

    @Test
    fun `sharing the logs sends one share event with the diagnostics and a file name`() =
        runTest(dispatcher) {
            logBuffer.log(LogLevel.Info, "net", "hello")
            val viewModel = viewModel()
            val event = async { viewModel.events.first() }
            viewModel.shareLogs()
            runCurrent()
            val expected = SettingsEvent.ShareLogs(text = viewModel.diagnosticsText(), fileName = LOG_FILE_NAME)
            assertEquals(expected, event.await())
        }

    @Test
    fun `saving the logs asks where to put a file named after the time`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            val event = async { viewModel.events.first() }
            viewModel.saveLogs()
            runCurrent()
            assertEquals(SettingsEvent.PickLogFile(fileName = LOG_FILE_NAME), event.await())
        }

    @Test
    fun `writes exactly the diagnostics and logs that they were saved`() =
        runTest(dispatcher) {
            logBuffer.log(LogLevel.Info, "net", "hello · world")
            val viewModel = viewModel()
            val expected = viewModel.diagnosticsText()
            val out = ByteArrayOutputStream()
            viewModel.writeLogs(out)
            assertEquals(expected, out.toString("UTF-8"))
            assertEquals("logs saved", logBuffer.entries.last().message)
        }

    private companion object {
        /** The log file's name at [FixedClock]'s time. */
        const val LOG_FILE_NAME = "wired-droid-log-20231114-221320.txt"
    }

    /** A clock that always reads 2023-11-14T22:13:20Z. */
    internal object FixedClock : Clock {
        private const val EPOCH_SECONDS = 1_700_000_000L

        override fun now(): Instant = Instant.fromEpochSeconds(EPOCH_SECONDS)
    }
}
