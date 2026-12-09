package zone.thewired.droid.feature.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.update.InstallFailure
import zone.thewired.droid.core.update.UpdateStatus
import zone.thewired.droid.feature.settings.SettingsTestDoubles.FakeSettingsRepository
import zone.thewired.droid.feature.settings.SettingsTestDoubles.releaseRoutes
import zone.thewired.droid.feature.settings.SettingsTestDoubles.updateCoordinator
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

@OptIn(ExperimentalCoroutinesApi::class)
class UpdatePromptViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeSettingsRepository()
    private val updaterScope = CoroutineScope(SupervisorJob() + dispatcher)

    @get:Rule
    val diagnostics = FailureDiagnostics()

    @get:Rule
    val folder = TemporaryFolder()

    private val updates by lazy {
        updateCoordinator(
            settings = repository,
            scope = updaterScope,
            log = diagnostics.log,
            directory = folder.root,
            routes = releaseRoutes,
        )
    }

    private val viewModel by lazy { UpdatePromptViewModel(updates) }

    @AfterTest
    fun tearDown() {
        updaterScope.cancel()
    }

    /** Comes to the front and waits for the release to be offered. */
    private suspend fun awaitOffer() {
        viewModel.onForeground()
        val release = assertNotNull(viewModel.offer.first { it != null })
        assertEquals("1.1.0", release.version.name)
    }

    @Test
    fun `the offer and the status are the coordinator's`() =
        runTest(dispatcher) {
            assertSame(updates.offer, viewModel.offer)
            assertSame(updates.status, viewModel.status)
        }

    @Test
    fun `later stops offering the release that coming to the front found`() =
        runTest(dispatcher) {
            awaitOffer()
            viewModel.later()
            assertNull(viewModel.offer.value)
        }

    @Test
    fun `skip remembers the version and stops offering it`() =
        runTest(dispatcher) {
            awaitOffer()
            viewModel.skip()
            runCurrent()
            assertNull(viewModel.offer.value)
            assertEquals(1_001_000, repository.current.value.skippedUpdateCode)
        }

    @Test
    fun `install downloads the release that is offered`() =
        runTest(dispatcher) {
            awaitOffer()
            viewModel.install()
            val status = viewModel.status.first { it is UpdateStatus.InstallFailed }
            assertEquals(InstallFailure.Refused, assertIs<UpdateStatus.InstallFailed>(status).reason)
        }
}
