package zone.thewired.droid.core.update

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.Fixtures
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class UpdateCoordinatorTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** Settings held in memory. */
    internal class FakeSettings : AppSettingsRepository {
        override val settings = MutableStateFlow(AppSettings())

        override suspend fun update(transform: (AppSettings) -> AppSettings) {
            settings.value = transform(settings.value)
        }
    }

    /** A clock that only moves when the test says so. */
    internal class MovableClock(
        var millis: Long = START,
    ) : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(millis)
    }

    /** Everything one test needs, wired to answer from [routes] and to count requests. */
    private inner class Rig(
        routes: Map<String, String>,
        blocker: UpdateEnvironment,
        gate: CompletableDeferred<Unit>? = null,
        test: TestScope,
    ) {
        val settings = FakeSettings()
        val clock = MovableClock()
        var requests = 0
        val coordinator =
            UpdateCoordinator(
                settings = settings,
                lookup =
                    ReleaseLookup(
                        http = HttpClient(engine(routes = routes, gate = gate, test = test)),
                        log = diagnostics.log,
                    ),
                environment = blocker,
                clock = clock,
                scope = test.backgroundScope,
                log = diagnostics.log,
                installation = unusedInstallation(),
            )

        fun current(): AppSettings = settings.settings.value

        /** The checks never install, so this is never asked for anything. */
        private fun unusedInstallation() =
            UpdateInstallation(
                downloader =
                    ApkDownloader(
                        http = HttpClient(MockEngine { respond(content = "") }),
                        directory = File("unused"),
                        log = diagnostics.log,
                    ),
                installer =
                    object : ApkInstaller {
                        override fun install(file: File) = Unit
                    },
                results = MutableSharedFlow(),
            )

        /** An engine that answers from [routes] once [gate] opens, on the scheduler of [test]. */
        private fun engine(
            routes: Map<String, String>,
            gate: CompletableDeferred<Unit>?,
            test: TestScope,
        ): MockEngine =
            MockEngine(
                MockEngineConfig().apply {
                    dispatcher = StandardTestDispatcher(test.testScheduler)
                    addHandler { request ->
                        requests++
                        gate?.await()
                        val body = routes[request.url.toString()]
                        if (body == null) {
                            respond(content = "", status = HttpStatusCode.NotFound)
                        } else {
                            respond(content = body, status = HttpStatusCode.OK)
                        }
                    }
                },
            )
    }

    private val newer =
        mapOf(
            LATEST_RELEASE_URL to Fixtures.read("github/releases-latest-1.1.0.json"),
            "$DOWNLOADS/v1.1.0/SHA256SUMS" to Fixtures.read("github/SHA256SUMS-1.1.0"),
        )
    private val same =
        mapOf(
            LATEST_RELEASE_URL to Fixtures.read("github/releases-latest.json"),
            "$DOWNLOADS/v1.0.0/SHA256SUMS" to Fixtures.read("github/SHA256SUMS"),
        )

    private fun environment(
        packageName: String = "zone.thewired.droid",
        installer: String? = null,
    ) = UpdateEnvironment(
        packageName = packageName,
        versionCode = 1_000_000,
        versionName = "1.0.0",
        installerPackage = installer,
    )

    private fun TestScope.rig(
        routes: Map<String, String> = newer,
        env: UpdateEnvironment = environment(),
        gate: CompletableDeferred<Unit>? = null,
    ) = Rig(routes = routes, blocker = env, gate = gate, test = this)

    @Test
    fun `starts idle with no offer`() =
        runTest {
            val rig = rig()
            assertEquals(UpdateStatus.Idle, rig.coordinator.status.value)
            assertNull(rig.coordinator.offer.value)
        }

    @Test
    fun `starts off for a debug build`() =
        runTest {
            val rig = rig(env = environment(packageName = "zone.thewired.droid.debug"))
            assertEquals(UpdateStatus.Off(UpdateBlocker.OtherBuild), rig.coordinator.status.value)
        }

    @Test
    fun `starts off for a store install`() =
        runTest {
            val rig = rig(env = environment(installer = "org.fdroid.fdroid"))
            assertEquals(UpdateStatus.Off(UpdateBlocker.StoreInstall), rig.coordinator.status.value)
        }

    @Test
    fun `an off copy checks nothing, even on request`() =
        runTest {
            val rig = rig(env = environment(installer = "dev.imranr.obtainium"))
            rig.coordinator.onForeground()
            rig.coordinator.checkNow()
            runCurrent()
            assertEquals(0, rig.requests)
            assertEquals(UpdateStatus.Off(UpdateBlocker.StoreInstall), rig.coordinator.status.value)
        }

    @Test
    fun `an automatic check offers a newer release`() =
        runTest {
            val rig = rig()
            rig.coordinator.onForeground()
            runCurrent()
            val release = assertIs<UpdateStatus.Available>(rig.coordinator.status.value).release
            assertEquals(1_001_000, release.version.code)
            assertEquals(release, rig.coordinator.offer.value)
            assertEquals(START, rig.current().lastUpdateCheckMillis)
        }

    @Test
    fun `a check that finds the installed version is up to date`() =
        runTest {
            val rig = rig(routes = same)
            rig.coordinator.onForeground()
            runCurrent()
            assertEquals(UpdateStatus.UpToDate, rig.coordinator.status.value)
            assertNull(rig.coordinator.offer.value)
        }

    @Test
    fun `a failed check shows the failure and offers nothing`() =
        runTest {
            val rig = rig(routes = emptyMap())
            rig.coordinator.onForeground()
            runCurrent()
            assertEquals(UpdateStatus.CheckFailed(LookupFailure.Refused), rig.coordinator.status.value)
            assertNull(rig.coordinator.offer.value)
            assertEquals(START, rig.current().lastUpdateCheckMillis)
        }

    @Test
    fun `the switch off stops the automatic check`() =
        runTest {
            val rig = rig()
            rig.settings.update { it.copy(isUpdateCheckEnabled = false) }
            rig.coordinator.onForeground()
            runCurrent()
            assertEquals(0, rig.requests)
            assertEquals(UpdateStatus.Idle, rig.coordinator.status.value)
        }

    @Test
    fun `a check under 24 hours after the last is skipped`() =
        runTest {
            val rig = rig()
            rig.settings.update { it.copy(lastUpdateCheckMillis = START - 3.hours.inWholeMilliseconds) }
            rig.coordinator.onForeground()
            runCurrent()
            assertEquals(0, rig.requests)
        }

    @Test
    fun `a check exactly 24 hours after the last runs`() =
        runTest {
            val rig = rig()
            rig.settings.update { it.copy(lastUpdateCheckMillis = START - 24.hours.inWholeMilliseconds) }
            rig.coordinator.onForeground()
            runCurrent()
            assertIs<UpdateStatus.Available>(rig.coordinator.status.value)
        }

    @Test
    fun `a manual check ignores the switch and the 24 hours`() =
        runTest {
            val rig = rig()
            rig.settings.update { current ->
                current.copy(
                    isUpdateCheckEnabled = false,
                    lastUpdateCheckMillis =
                        START - 5.minutes.inWholeMilliseconds,
                )
            }
            rig.coordinator.checkNow()
            runCurrent()
            assertIs<UpdateStatus.Available>(rig.coordinator.status.value)
            assertEquals(2, rig.requests)
        }

    @Test
    fun `later hides the offer but keeps the status`() =
        runTest {
            val rig = rig()
            rig.coordinator.checkNow()
            runCurrent()
            rig.coordinator.later()
            assertNull(rig.coordinator.offer.value)
            assertIs<UpdateStatus.Available>(rig.coordinator.status.value)
        }

    @Test
    fun `skip stores the code and the daily check no longer offers it`() =
        runTest {
            val rig = rig()
            rig.coordinator.checkNow()
            runCurrent()
            rig.coordinator.skip()
            runCurrent()
            assertNull(rig.coordinator.offer.value)
            assertEquals(1_001_000, rig.current().skippedUpdateCode)

            rig.clock.millis += 25.hours.inWholeMilliseconds
            rig.coordinator.onForeground()
            runCurrent()
            assertIs<UpdateStatus.Available>(rig.coordinator.status.value)
            assertNull(rig.coordinator.offer.value)
        }

    @Test
    fun `a manual check offers a skipped version`() =
        runTest {
            val rig = rig()
            rig.settings.update { it.copy(skippedUpdateCode = 1_001_000) }
            rig.coordinator.checkNow()
            runCurrent()
            val offered = assertNotNull(rig.coordinator.offer.value)
            assertEquals(1_001_000, offered.version.code)
        }

    @Test
    fun `skip with no offer changes nothing`() =
        runTest {
            val rig = rig()
            rig.coordinator.skip()
            runCurrent()
            assertNull(rig.current().skippedUpdateCode)
        }

    @Test
    fun `a check while one runs is ignored`() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val rig = rig(gate = gate)
            rig.coordinator.checkNow()
            rig.coordinator.checkNow()
            rig.coordinator.onForeground()
            runCurrent()
            assertEquals(UpdateStatus.Checking, rig.coordinator.status.value)
            gate.complete(Unit)
            runCurrent()
            assertEquals(2, rig.requests)
            assertIs<UpdateStatus.Available>(rig.coordinator.status.value)
        }

    private companion object {
        /** The moment the fake clock starts at, in epoch milliseconds. */
        const val START = 1_800_000_000_000L

        /** Where release files are downloaded from. */
        const val DOWNLOADS = "https://github.com/TheStranjer/Wired-Droid/releases/download"
    }
}
