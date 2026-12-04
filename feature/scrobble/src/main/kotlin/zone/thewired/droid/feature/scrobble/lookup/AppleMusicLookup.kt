package zone.thewired.droid.feature.scrobble.lookup

import io.ktor.client.HttpClient
import io.ktor.http.Url
import kotlinx.serialization.Serializable
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.trackinfo.HttpTrackLookup
import zone.thewired.droid.core.trackinfo.LookupResult
import zone.thewired.droid.core.trackinfo.TrackGuess

/** The lookup's name, in logs and in its guesses. */
private const val SOURCE = "applemusic"

/** The hosts Apple Music and old iTunes Store links use. */
private val APPLE_HOSTS = setOf("music.apple.com", "geo.music.apple.com", "itunes.apple.com")

/** An iTunes track id. */
private val TRACK_ID = Regex("""\d+""")

/** A storefront: a two-letter country code. */
private val STOREFRONT = Regex("""[A-Za-z]{2}""")

/** The storefront of a link that names none. */
private const val DEFAULT_STOREFRONT = "us"

/** The tracking parameter Apple adds to the links it answers with. */
private val TRACKING_PARAMETER = Regex("""[?&]uo=\d+""")

/** What the iTunes Lookup API answers. */
@Serializable
internal data class ITunesLookup(
    /** How many results there are. */
    val resultCount: Int = 0,
    /** What was found; empty for an unknown id. */
    val results: List<ITunesTrack> = emptyList(),
)

/** One result of an iTunes lookup. */
@Serializable
internal data class ITunesTrack(
    /** What kind of thing this is; `track` for a song. */
    val wrapperType: String = "",
    /** The track's title. */
    val trackName: String = "",
    /** The artist's name. */
    val artistName: String? = null,
    /** The album's name. */
    val collectionName: String? = null,
    /** The track's length in milliseconds. */
    val trackTimeMillis: Long? = null,
    /** The store's own link to the track. */
    val trackViewUrl: String? = null,
)

/** Looks up Apple Music and iTunes Store track links through the public iTunes Lookup API, which needs no key. */
internal class AppleMusicLookup(
    http: HttpClient,
    log: LogSink,
) : HttpTrackLookup(http = http, log = log) {
    override val name: String = SOURCE

    override val priority: Int = 10

    override fun handles(url: Url): Boolean = url.host.lowercase() in APPLE_HOSTS && trackId(url) != null

    override suspend fun resolve(url: Url): LookupResult {
        val id = trackId(url) ?: return LookupResult.NotHandled
        val address = "https://itunes.apple.com/lookup?id=$id&country=${storefront(url)}&entity=song"
        val text = fetchText(address) ?: return LookupResult.Failed(detail = "no lookup answer")
        return read(text = text, pasted = url)
    }

    /** What the lookup answer [text] says the [pasted] link plays. */
    private fun read(
        text: String,
        pasted: Url,
    ): LookupResult {
        val answer = decodeJson(strategy = ITunesLookup.serializer(), text = text)
        val track = answer?.results.orEmpty().firstOrNull { it.wrapperType == "track" && it.trackName.isNotBlank() }
        return when {
            answer == null -> LookupResult.Failed(detail = "unreadable lookup answer")
            track == null -> LookupResult.Failed(detail = "no such track")
            else -> LookupResult.Found(track.toGuess(pasted))
        }
    }
}

/**
 * The track id in [url]: the `i` parameter of an album link, or the last path segment of a song link. Null when
 * it has none or it is not all digits.
 */
internal fun trackId(url: Url): String? {
    val segments = pathSegments(url)
    val kind = if (hasStorefront(segments)) segments.getOrNull(1) else segments.firstOrNull()
    val candidate =
        when (kind) {
            "album" -> url.parameters["i"]
            "song" -> segments.last()
            else -> null
        }
    return candidate?.takeIf { TRACK_ID.matches(it) }
}

/** The storefront of [url]: its first path segment when that is two letters, else `us`. */
internal fun storefront(url: Url): String {
    val segments = pathSegments(url)
    return if (hasStorefront(segments)) segments.first() else DEFAULT_STOREFRONT
}

/** The non-empty segments of [url]'s path. */
private fun pathSegments(url: Url): List<String> = url.encodedPath.split('/').filter { it.isNotEmpty() }

/** Whether the path [segments] start with a storefront. */
private fun hasStorefront(segments: List<String>): Boolean = segments.firstOrNull()?.let(STOREFRONT::matches) == true

/** This track as a guess, linked to the store's own address without tracking, else to the [pasted] link. */
private fun ITunesTrack.toGuess(pasted: Url): TrackGuess =
    TrackGuess(
        title = trackName,
        artist = artistName,
        album = collectionName,
        lengthMillis = trackTimeMillis,
        externalLink = trackViewUrl?.replace(regex = TRACKING_PARAMETER, replacement = "") ?: pasted.toString(),
        isArtistGuessed = false,
        source = SOURCE,
    )
