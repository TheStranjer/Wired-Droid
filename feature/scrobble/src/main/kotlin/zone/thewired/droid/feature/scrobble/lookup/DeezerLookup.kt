package zone.thewired.droid.feature.scrobble.lookup

import io.ktor.client.HttpClient
import io.ktor.http.Url
import kotlinx.serialization.Serializable
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.trackinfo.HttpTrackLookup
import zone.thewired.droid.core.trackinfo.LookupResult
import zone.thewired.droid.core.trackinfo.TrackGuess

/** The lookup's name, in logs and in its guesses. */
private const val SOURCE = "deezer"

/** The API counts a track's length in seconds. */
private const val MILLIS_PER_SECOND = 1000L

/** The hosts Deezer links use. */
private val DEEZER_HOSTS = setOf("deezer.com", "www.deezer.com")

/** A Deezer track id. */
private val TRACK_ID = Regex("""\d+""")

/** What Deezer's API answers about a track; an unknown id answers with [error] instead. */
@Serializable
internal data class DeezerTrack(
    /** The track's title. */
    val title: String = "",
    /** The track's length in seconds. */
    val duration: Long? = null,
    /** The track's page. */
    val link: String? = null,
    /** Who plays it. */
    val artist: DeezerName? = null,
    /** The album it is on. */
    val album: DeezerTitle? = null,
    /** Why there is no track. */
    val error: DeezerError? = null,
)

/** A Deezer object known by its name, such as an artist. */
@Serializable
internal data class DeezerName(
    /** The name. */
    val name: String = "",
)

/** A Deezer object known by its title, such as an album. */
@Serializable
internal data class DeezerTitle(
    /** The title. */
    val title: String = "",
)

/** Deezer's account of a request it could not answer. */
@Serializable
internal data class DeezerError(
    /** Deezer's error number. */
    val code: Int = 0,
)

/**
 * Looks up Deezer track links through Deezer's public API. Short links are left to the lookups that follow
 * redirects.
 */
internal class DeezerLookup(
    http: HttpClient,
    log: LogSink,
) : HttpTrackLookup(http = http, log = log) {
    override val name: String = SOURCE

    override val priority: Int = 10

    override fun handles(url: Url): Boolean = url.host.lowercase() in DEEZER_HOSTS && deezerTrackId(url) != null

    override suspend fun resolve(url: Url): LookupResult {
        val id = deezerTrackId(url) ?: return LookupResult.NotHandled
        val text =
            fetchText("https://api.deezer.com/track/$id")
                ?: return LookupResult.Failed(detail = "no API answer")
        return read(text = text, id = id)
    }

    /** What the API answer [text] says the track [id] is. */
    private fun read(
        text: String,
        id: String,
    ): LookupResult {
        val answer = decodeJson(strategy = DeezerTrack.serializer(), text = text)
        return when {
            answer == null -> LookupResult.Failed(detail = "unreadable API answer")
            answer.error != null || answer.title.isBlank() -> LookupResult.Failed(detail = "no such track")
            else -> LookupResult.Found(answer.toGuess(id))
        }
    }
}

/** The track id in [url]: the digits after `track` in its path, or null when it has none. */
internal fun deezerTrackId(url: Url): String? {
    val segments = url.encodedPath.split('/')
    val marker = segments.indexOf("track")
    val candidate = if (marker < 0) null else segments.getOrNull(marker + 1)
    return candidate?.takeIf { TRACK_ID.matches(it) }
}

/** This answer about the track [id] as a guess. */
private fun DeezerTrack.toGuess(id: String): TrackGuess =
    TrackGuess(
        title = title,
        artist = artist?.name.orEmpty().ifBlank { null },
        album = album?.title.orEmpty().ifBlank { null },
        lengthMillis = duration?.times(MILLIS_PER_SECOND),
        externalLink = link ?: "https://www.deezer.com/track/$id",
        source = SOURCE,
    )
