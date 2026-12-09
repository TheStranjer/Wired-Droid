package zone.thewired.droid.core.update

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.Fixtures
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** The install half of [UpdateCoordinator]. */
@OptIn(ExperimentalCoroutinesApi::class)
class UpdateCoordinatorInstallTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @get:Rule
    val folder = TemporaryFolder()

    /** An installer that only records what it was handed. */
    private class FakeInstaller : ApkInstaller {
        val files = mutableListOf<File>()

        override fun install(file: File) {
            files += file
        }
    }

    private val release =
        mapOf(
            LATEST_RELEASE_URL to Fixtures.read("github/releases-latest-1.1.0.json"),
            "$DOWNLOADS/SHA256SUMS" to "${sha256Of(BODY)}  wired-droid-1.1.0.apk",
        )
    private val installable = release + (APK_URL to BODY)

    private fun sha256Of(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.encodeToByteArray()).toHexString()

    /** A coordinator that answers from [routes]; the APK waits for [gate], or is cut off when [isCut]. */
    private inner class Rig(
        test: TestScope,
        routes: Map<String, String> = installable,
        directory: File = File(folder.root, "updates"),
        gate: CompletableDeferred<Unit>? = null,
        isCut: Boolean = false,
    ) {
        var requests = 0
        val installer = FakeInstaller()
        val results = MutableSharedFlow<InstallOutcome>(extraBufferCapacity = 1)
        private val dispatcher = StandardTestDispatcher(test.testScheduler)
        private val http =
            HttpClient(
                MockEngine(
                    MockEngineConfig().also { config ->
                        config.dispatcher = dispatcher
                        config.addHandler { request ->
                            requests++
                            val url = request.url.toString()
                            if (url == APK_URL) {
                                gate?.await()
                                if (isCut) throw IOException("cut")
                            }
                            val body = routes[url]
                            if (body == null) {
                                respond(content = "", status = HttpStatusCode.NotFound)
                            } else {
                                respond(content = body, status = HttpStatusCode.OK)
                            }
                        }
                    },
                ),
            )
        val coordinator =
            UpdateCoordinator(
                settings = UpdateCoordinatorTest.FakeSettings(),
                lookup = ReleaseLookup(http = http, log = diagnostics.log),
                environment =
                    UpdateEnvironment(
                        packageName = "zone.thewired.droid",
                        versionCode = 1_000_000,
                        versionName = "1.0.0",
                        installerPackage = null,
                    ),
                clock = UpdateCoordinatorTest.MovableClock(),
                scope = test.backgroundScope,
                log = diagnostics.log,
                installation =
                    UpdateInstallation(
                        downloader =
                            ApkDownloader(
                                http = http,
                                directory = directory,
                                log = diagnostics.log,
                                dispatcher = dispatcher,
                            ),
                        installer = installer,
                        results = results,
                    ),
            )

        val status: UpdateStatus
            get() = coordinator.status.value
    }

    /** Checks for the release on [rig] and answers it. */
    private fun TestScope.offered(rig: Rig): LatestRelease {
        rig.coordinator.checkNow()
        runCurrent()
        return assertIs<UpdateStatus.Available>(rig.status).release
    }

    /** Checks, installs and runs to the end, answering the release. */
    private fun TestScope.installed(rig: Rig): LatestRelease {
        val found = offered(rig)
        rig.coordinator.install()
        runCurrent()
        return found
    }

    @Test
    fun `install downloads and hands the file to the installer`() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val rig = Rig(test = this, gate = gate)
            val found = offered(rig)
            rig.coordinator.install()
            assertNull(rig.coordinator.offer.value)
            runCurrent()
            assertEquals(UpdateStatus.Downloading(release = found, bytesRead = 0), rig.status)
            gate.complete(Unit)
            runCurrent()
            assertEquals(UpdateStatus.Installing(found), rig.status)
            assertEquals(
                BODY,
                rig.installer.files
                    .single()
                    .readText(),
            )
        }

    @Test
    fun `a wrong checksum fails the install`() =
        runTest {
            val wrong = installable + (APK_URL to "other apk")
            val rig = Rig(test = this, routes = wrong)
            val found = installed(rig)
            assertEquals(
                UpdateStatus.InstallFailed(release = found, reason = InstallFailure.ChecksumMismatch),
                rig.status,
            )
            assertEquals(emptyList(), rig.installer.files)
        }

    @Test
    fun `a refused download fails the install, and a check works again`() =
        runTest {
            val rig = Rig(test = this, routes = release)
            val found = installed(rig)
            assertEquals(UpdateStatus.InstallFailed(release = found, reason = InstallFailure.Refused), rig.status)
            rig.coordinator.checkNow()
            runCurrent()
            assertIs<UpdateStatus.Available>(rig.status)
        }

    @Test
    fun `a cut download is a network failure`() =
        runTest {
            val rig = Rig(test = this, isCut = true)
            val found = installed(rig)
            assertEquals(UpdateStatus.InstallFailed(release = found, reason = InstallFailure.Network), rig.status)
        }

    @Test
    fun `an unwritable directory is a storage failure`() =
        runTest {
            val rig = Rig(test = this, directory = File(folder.newFile("blocker"), "updates"))
            val found = installed(rig)
            assertEquals(UpdateStatus.InstallFailed(release = found, reason = InstallFailure.Storage), rig.status)
        }

    @Test
    fun `the installer refusing fails the install`() =
        runTest {
            val rig = Rig(test = this)
            val found = installed(rig)
            rig.results.tryEmit(InstallOutcome.Failed("declined"))
            runCurrent()
            assertEquals(UpdateStatus.InstallFailed(release = found, reason = InstallFailure.Rejected), rig.status)
        }

    @Test
    fun `the installer succeeding leaves the app up to date`() =
        runTest {
            val rig = Rig(test = this)
            val found = installed(rig)
            assertEquals(UpdateStatus.Installing(found), rig.status)
            rig.results.tryEmit(InstallOutcome.Installed)
            runCurrent()
            assertEquals(UpdateStatus.UpToDate, rig.status)
        }

    @Test
    fun `a failure with no install under way changes nothing`() =
        runTest {
            val rig = Rig(test = this)
            runCurrent()
            rig.results.tryEmit(InstallOutcome.Failed(null))
            runCurrent()
            assertEquals(UpdateStatus.Idle, rig.status)
        }

    @Test
    fun `install does nothing unless a release is available`() =
        runTest {
            val rig = Rig(test = this)
            rig.coordinator.install()
            runCurrent()
            assertEquals(UpdateStatus.Idle, rig.status)
            assertEquals(0, rig.requests)
        }

    @Test
    fun `checks and a second install are ignored while one is under way`() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val rig = Rig(test = this, gate = gate)
            val found = installed(rig)
            val asked = rig.requests
            rig.coordinator.checkNow()
            rig.coordinator.install()
            runCurrent()
            assertEquals(UpdateStatus.Downloading(release = found, bytesRead = 0), rig.status)
            assertEquals(asked, rig.requests)
            gate.complete(Unit)
            runCurrent()
            rig.coordinator.checkNow()
            runCurrent()
            assertIs<UpdateStatus.Installing>(rig.status)
            assertEquals(asked, rig.requests)
        }

    private companion object {
        const val BODY = "fake apk"

        /** Where the files of release 1.1.0 are downloaded from. */
        const val DOWNLOADS = "https://github.com/TheStranjer/Wired-Droid/releases/download/v1.1.0"

        const val APK_URL = "$DOWNLOADS/wired-droid-1.1.0.apk"
    }
}
