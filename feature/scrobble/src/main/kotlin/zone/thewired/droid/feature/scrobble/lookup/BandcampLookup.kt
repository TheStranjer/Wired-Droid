package zone.thewired.droid.feature.scrobble.lookup

import io.ktor.client.HttpClient
import io.ktor.http.Url
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.trackinfo.HttpTrackLookup
import zone.thewired.droid.core.trackinfo.LookupResult
import zone.thewired.droid.core.trackinfo.PageMetadata
import zone.thewired.droid.core.trackinfo.TrackGuess

/** The lookup's name, in logs and in its guesses. */
private const val SOURCE = "bandcamp"

/** How the host of an artist's Bandcamp site ends. */
private const val HOST_SUFFIX = ".bandcamp.com"

/** How the path of a track page starts; the track's slug follows. */
private const val TRACK_PREFIX = "/track/"

/**
 * Looks up Bandcamp track pages through the `MusicRecording` in their JSON-LD. The data is the artist's own, so
 * nothing is guessed. Sites on an artist's own domain cannot be told by their host and are not handled.
 */
internal class BandcampLookup(
    http: HttpClient,
    log: LogSink,
) : HttpTrackLookup(http = http, log = log) {
    override val name: String = SOURCE

    override val priority: Int = 10

    override fun handles(url: Url): Boolean =
        url.host.lowercase().endsWith(HOST_SUFFIX) &&
            url.encodedPath.startsWith(TRACK_PREFIX) &&
            url.encodedPath.length > TRACK_PREFIX.length

    override suspend fun resolve(url: Url): LookupResult {
        val canonical = "https://${url.host}${url.encodedPath}"
        val text = fetchText(canonical) ?: return LookupResult.Failed(detail = "no page")
        val recording = PageMetadata.parse(text).recording ?: return LookupResult.Failed(detail = "no recording")
        val guess =
            TrackGuess(
                title = recording.name,
                artist = recording.artist,
                album = recording.album,
                lengthMillis = recording.lengthMillis,
                externalLink = canonical,
                source = SOURCE,
            )
        return LookupResult.Found(guess)
    }
}
