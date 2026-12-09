package zone.thewired.droid.core.update

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.mockHttpClient
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class UpdateModuleTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Test
    fun `provides a lookup that asks the client`() =
        runTest {
            val lookup = UpdateModule.releaseLookup(http = mockHttpClient(emptyMap()), log = diagnostics.log)
            assertEquals(ReleaseLookupResult.Failed(LookupFailure.Refused), lookup.latest())
        }

    @Test
    fun `provides an installation that downloads into the cache`() =
        runTest {
            val context: Context = ApplicationProvider.getApplicationContext()
            val installation =
                UpdateModule.updateInstallation(
                    context = context,
                    http = mockHttpClient(emptyMap()),
                    log = diagnostics.log,
                )
            val release =
                LatestRelease(
                    version = ReleaseVersion(name = "1.1.0", code = 1_001_000),
                    notes = "",
                    apkName = "app.apk",
                    apkUrl = "https://example.com/app.apk",
                    apkSize = 1L,
                    sha256 = "0".repeat(64),
                )
            val result = installation.downloader.download(release) {}
            assertEquals(DownloadResult.Failed(DownloadFailure.Refused), result)
            assertTrue(File(context.cacheDir, "updates").isDirectory)
            assertIs<SystemApkInstaller>(installation.installer)
            assertSame(InstallResults.outcomes, installation.results)
        }
}
