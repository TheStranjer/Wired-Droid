package zone.thewired.droid.core.update

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import java.io.IOException

/** Where GitHub answers with the latest release of Wired Droid. */
public const val LATEST_RELEASE_URL: String = "https://api.github.com/repos/TheStranjer/Wired-Droid/releases/latest"

/** The tag the breadcrumbs of the lookup are written under. */
private const val TAG = "ReleaseLookup"

/** The name of the asset that lists the hash of each release file. */
private const val SUMS_NAME = "SHA256SUMS"

/** The ending of the name of the asset to install. */
private const val APK_SUFFIX = ".apk"

/** The start every download address must have: plain HTTP is never allowed. */
private const val HTTPS_PREFIX = "https://"

/** Reads GitHub's answer, ignoring the many fields the lookup has no use for. */
private val JSON = Json { ignoreUnknownKeys = true }

/**
 * Asks GitHub which release is the latest and where its APK and checksum are,
 * through [http], writing breadcrumbs to [log]. [releasesUrl] is the address of
 * the "latest release" answer.
 */
public class ReleaseLookup(
    private val http: HttpClient,
    private val log: LogSink,
    private val releasesUrl: String = LATEST_RELEASE_URL,
) {
    /** The latest release, or why it couldn't be found. */
    public suspend fun latest(): ReleaseLookupResult {
        crumb("lookup requested")
        return try {
            fetchLatest()
        } catch (e: IOException) {
            failed(reason = LookupFailure.Network, detail = e.javaClass.simpleName)
        }
    }

    /** Runs the lookup and answers every outcome but a thrown [IOException]. */
    private suspend fun fetchLatest(): ReleaseLookupResult {
        val listing = fetch(releasesUrl, github = true)
        val listingText = listing.text ?: return refused(listing.status)
        val release = decode(listingText) ?: return failed(reason = LookupFailure.Malformed, detail = "bad json")
        val version =
            releaseVersionOf(release.tag) ?: return failed(reason = LookupFailure.Malformed, detail = "bad tag")
        val apk = release.assets.singleOrNull { it.name.endsWith(APK_SUFFIX) }
        val sums = release.assets.firstOrNull { it.name == SUMS_NAME }
        if (apk == null || sums == null) {
            return failed(reason = LookupFailure.Malformed, detail = "need one apk and $SUMS_NAME")
        }
        if (!apk.url.startsWith(HTTPS_PREFIX) || !sums.url.startsWith(HTTPS_PREFIX)) {
            return failed(reason = LookupFailure.Malformed, detail = "download is not https")
        }
        val sumsResponse = fetch(sums.url, github = false)
        val sumsText = sumsResponse.text ?: return refused(sumsResponse.status)
        val sha256 = checksumOf(sums = sumsText, fileName = apk.name)
        return if (sha256 == null) {
            failed(reason = LookupFailure.Malformed, detail = "no checksum for ${apk.name}")
        } else {
            crumb("release v${version.name} found, apk ${apk.name}")
            val notes = release.body.orEmpty()
            ReleaseLookupResult.Found(
                LatestRelease(
                    version = version,
                    notes = notes,
                    apkName = apk.name,
                    apkUrl = apk.url,
                    apkSize = apk.size,
                    sha256 = sha256,
                ),
            )
        }
    }

    /** What [url] answered: its [Fetched.status] and, on success, its [Fetched.text]. */
    private suspend fun fetch(
        url: String,
        github: Boolean,
    ): Fetched {
        val response =
            http.get(url) {
                if (github) {
                    header(key = "Accept", value = "application/vnd.github+json")
                    header(key = "X-GitHub-Api-Version", value = "2022-11-28")
                }
            }
        val status = response.status
        return Fetched(text = if (status.isSuccess()) response.bodyAsText() else null, status = status.value)
    }

    /** [text] as a release, or null when it isn't one. */
    private fun decode(text: String): ReleaseDto? =
        try {
            JSON.decodeFromString<ReleaseDto>(text)
        } catch (_: IllegalArgumentException) {
            // kotlinx.serialization's SerializationException is an IllegalArgumentException too.
            null
        }

    /** A failure because the server answered [status], which isn't a success. */
    private fun refused(status: Int): ReleaseLookupResult = failed(reason = LookupFailure.Refused, detail = "$status")

    /** A failure for [reason], noting [detail] in the breadcrumb. */
    private fun failed(
        reason: LookupFailure,
        detail: String,
    ): ReleaseLookupResult {
        crumb("lookup failed: $reason ($detail)")
        return ReleaseLookupResult.Failed(reason)
    }

    /** Writes [message] to the log at debug level. */
    private fun crumb(message: String) {
        log.log(level = LogLevel.Debug, tag = TAG, message = message)
    }

    /** An answer: [text] is its body when [status] was a success, otherwise null. */
    private data class Fetched(
        val text: String?,
        val status: Int,
    )
}
