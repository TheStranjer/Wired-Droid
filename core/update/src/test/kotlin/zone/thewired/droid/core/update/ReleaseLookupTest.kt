package zone.thewired.droid.core.update

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.core.testing.mockHttpClient
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals

class ReleaseLookupTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val url = "https://example.test/latest"
    private val sumsUrl = "https://github.com/TheStranjer/Wired-Droid/releases/download/v1.0.0/SHA256SUMS"
    private val listing = Fixtures.read("github/releases-latest.json")
    private val sums = Fixtures.read("github/SHA256SUMS")

    private suspend fun lookup(routes: Map<String, String>): ReleaseLookupResult =
        ReleaseLookup(http = mockHttpClient(routes), log = diagnostics.log, releasesUrl = url).latest()

    private fun assertFailed(
        reason: LookupFailure,
        result: ReleaseLookupResult,
    ) {
        assertEquals(ReleaseLookupResult.Failed(reason), result)
    }

    private fun asset(
        name: String,
        url: String = "https://x.test/$name",
    ) = """{"name":"$name","size":1,"browser_download_url":"$url"}"""

    private fun listingWith(
        vararg assets: String,
        tag: String = "v1.0.0",
    ) = """{"tag_name":"$tag","assets":[${assets.joinToString(",")}]}"""

    @Test
    fun `finds the latest release`() =
        runTest {
            val result = lookup(mapOf(url to listing, sumsUrl to sums))
            val base = "https://github.com/TheStranjer/Wired-Droid/releases/download/v1.0.0"
            val expected =
                LatestRelease(
                    version = ReleaseVersion(name = "1.0.0", code = 1_000_000),
                    notes = "The first stable release of Wired Droid.\n- Several accounts on several servers\n",
                    apkName = "wired-droid-1.0.0.apk",
                    apkUrl = "$base/wired-droid-1.0.0.apk",
                    apkSize = 8_283_459,
                    sha256 = "80622c85a663992cb36ce91ae625e768eb63a740aed7470e02f9383ad7e5fe75",
                )
            assertEquals(ReleaseLookupResult.Found(expected), result)
        }

    @Test
    fun `uses empty notes when the release has none`() =
        runTest {
            val body = listingWith(asset("SHA256SUMS", sumsUrl), asset("a.apk"))
            val result = lookup(mapOf(url to body, sumsUrl to "${"a".repeat(64)}  a.apk"))
            assertEquals("", (result as ReleaseLookupResult.Found).release.notes)
        }

    @Test
    fun `is refused when the release url answers 404`() =
        runTest {
            assertFailed(LookupFailure.Refused, lookup(emptyMap()))
        }

    @Test
    fun `is refused when the sums answer 404`() =
        runTest {
            assertFailed(LookupFailure.Refused, lookup(mapOf(url to listing)))
        }

    @Test
    fun `is malformed when the json is invalid`() =
        runTest {
            assertFailed(LookupFailure.Malformed, lookup(mapOf(url to "not json")))
        }

    @Test
    fun `is malformed when the tag is not a version`() =
        runTest {
            val body = listingWith(asset("SHA256SUMS", sumsUrl), asset("a.apk"), tag = "nightly")
            assertFailed(LookupFailure.Malformed, lookup(mapOf(url to body, sumsUrl to sums)))
        }

    @Test
    fun `is malformed without an apk`() =
        runTest {
            val body = listingWith(asset("SHA256SUMS", sumsUrl))
            assertFailed(LookupFailure.Malformed, lookup(mapOf(url to body, sumsUrl to sums)))
        }

    @Test
    fun `is malformed with two apks`() =
        runTest {
            val body = listingWith(asset("SHA256SUMS", sumsUrl), asset("a.apk"), asset("b.apk"))
            assertFailed(LookupFailure.Malformed, lookup(mapOf(url to body, sumsUrl to sums)))
        }

    @Test
    fun `is malformed without a sums asset`() =
        runTest {
            val body = listingWith(asset("a.apk"))
            assertFailed(LookupFailure.Malformed, lookup(mapOf(url to body)))
        }

    @Test
    fun `is malformed when the sums lack the apk`() =
        runTest {
            val body = listingWith(asset("SHA256SUMS", sumsUrl), asset("other.apk"))
            assertFailed(LookupFailure.Malformed, lookup(mapOf(url to body, sumsUrl to sums)))
        }

    @Test
    fun `is malformed when the apk url is plain http`() =
        runTest {
            val body = listingWith(asset("SHA256SUMS", sumsUrl), asset("a.apk", "http://x.test/a.apk"))
            assertFailed(LookupFailure.Malformed, lookup(mapOf(url to body, sumsUrl to sums)))
        }

    @Test
    fun `is malformed when the sums url is plain http`() =
        runTest {
            val body = listingWith(asset("SHA256SUMS", "http://x.test/SHA256SUMS"), asset("a.apk"))
            assertFailed(LookupFailure.Malformed, lookup(mapOf(url to body)))
        }

    @Test
    fun `fails with network when the request throws`() =
        runTest {
            val http = HttpClient(MockEngine { throw IOException("offline") })
            val result = ReleaseLookup(http = http, log = diagnostics.log, releasesUrl = url).latest()
            assertFailed(LookupFailure.Network, result)
        }
}
