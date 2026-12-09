package zone.thewired.droid.core.update

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.mockHttpClient
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class ApkDownloaderTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @get:Rule
    val folder = TemporaryFolder()

    private val served = mockHttpClient(mapOf(URL to BODY))

    private val directory: File
        get() = File(folder.root, "updates")

    private fun release(
        sha256: String = sha256Of(BODY),
        apkName: String = "app.apk",
    ) = LatestRelease(
        version = ReleaseVersion(name = "1.1.0", code = 1_001_000),
        notes = "",
        apkName = apkName,
        apkUrl = URL,
        apkSize = BODY.length.toLong(),
        sha256 = sha256,
    )

    private fun sha256Of(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.encodeToByteArray()).toHexString()

    private fun TestScope.downloader(
        http: HttpClient = served,
        into: File = directory,
    ) = ApkDownloader(
        http = http,
        directory = into,
        log = diagnostics.log,
        dispatcher = StandardTestDispatcher(testScheduler),
    )

    @Test
    fun `writes the file and reports progress when the hash matches`() =
        runTest {
            val progress = mutableListOf<Long>()
            val result = downloader().download(release()) { progress += it }
            val file = assertIs<DownloadResult.Done>(result).file
            assertEquals(File(directory, "app.apk"), file)
            assertEquals(BODY, file.readText())
            assertEquals(BODY.length.toLong(), progress.last())
        }

    @Test
    fun `removes the file when the hash differs`() =
        runTest {
            val result = downloader().download(release(sha256 = "0".repeat(64))) {}
            assertEquals(DownloadResult.Failed(DownloadFailure.ChecksumMismatch), result)
            assertFalse(File(directory, "app.apk").exists())
        }

    @Test
    fun `is refused when the server answers with an error`() =
        runTest {
            val result = downloader(http = mockHttpClient(emptyMap())).download(release()) {}
            assertEquals(DownloadResult.Failed(DownloadFailure.Refused), result)
            assertFalse(File(directory, "app.apk").exists())
        }

    @Test
    fun `is a network failure when the request throws`() =
        runTest {
            val offline = HttpClient(MockEngine { throw IOException("offline") })
            val result = downloader(http = offline).download(release()) {}
            assertEquals(DownloadResult.Failed(DownloadFailure.Network), result)
        }

    @Test
    fun `is a storage failure when the file cannot be opened`() =
        runTest {
            val blocked = File(folder.newFile("blocker"), "updates")
            val result = downloader(into = blocked).download(release()) {}
            assertEquals(DownloadResult.Failed(DownloadFailure.Storage), result)
        }

    @Test
    fun `is a storage failure when the disk is full`() =
        runTest {
            // Every write to /dev/full fails the way a full disk does.
            val link = File(folder.root, "full").toPath()
            Files.createSymbolicLink(link, File("/dev/full").toPath())
            val result = downloader().download(release(apkName = "../full")) {}
            assertEquals(DownloadResult.Failed(DownloadFailure.Storage), result)
        }

    @Test
    fun `empties the directory first`() =
        runTest {
            directory.mkdirs()
            val old = File(directory, "old.apk").apply { writeText("old") }
            val result = downloader().download(release()) {}
            assertIs<DownloadResult.Done>(result)
            assertFalse(old.exists())
        }

    private companion object {
        const val URL = "https://example.com/app.apk"
        const val BODY = "fake apk"
    }
}
