package zone.thewired.droid.feature.scrobble.lookup

import io.ktor.client.HttpClient
import io.ktor.http.HttpHeaders
import io.ktor.http.Url
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.trackinfo.HttpTrackLookup
import zone.thewired.droid.core.trackinfo.LookupResult
import zone.thewired.droid.core.trackinfo.PageMetadata
import zone.thewired.droid.core.trackinfo.TrackGuess

/** The lookup's name, in logs and in its guesses. */
private const val SOURCE = "spotify"

/** The host of Spotify's public pages. */
private const val SPOTIFY_HOST = "open.spotify.com"

/** The language asked for, which keeps the description's [SONG_KIND] stable. */
private const val PAGE_LANGUAGE = "en"

/** What separates the parts of a track page's description: artist, album, kind and year. */
private const val SEPARATOR = " · "

/** The kind a description names when the part before it is an album. */
private const val SONG_KIND = "Song"

/** The milliseconds in a second. */
private const val MILLIS_PER_SECOND = 1000L

/** The path of a track page, with or without a language prefix; the group is the track id. */
private val TRACK_PATH = Regex("""/(?:intl-[A-Za-z-]+/)?track/([A-Za-z0-9]{22})""")

/** Looks up Spotify track links through the head tags of the track's public page. */
internal class SpotifyLookup(
    http: HttpClient,
    log: LogSink,
) : HttpTrackLookup(http = http, log = log) {
    override val name: String = SOURCE

    override val priority: Int = 10

    override fun handles(url: Url): Boolean = url.host.lowercase() == SPOTIFY_HOST && spotifyTrackId(url) != null

    override suspend fun resolve(url: Url): LookupResult {
        val id = spotifyTrackId(url) ?: return LookupResult.NotHandled
        val canonical = "https://$SPOTIFY_HOST/track/$id"
        val headers = mapOf(HttpHeaders.AcceptLanguage to PAGE_LANGUAGE)
        val text = fetchText(address = canonical, headers = headers) ?: return LookupResult.Failed(detail = "no page")
        val guess = spotifyGuess(page = PageMetadata.parse(text), link = canonical)
        return guess?.let { LookupResult.Found(it) } ?: LookupResult.Failed(detail = "no title")
    }
}

/** The track id in the path of [url], or null when it is not a track's. */
internal fun spotifyTrackId(url: Url): String? = TRACK_PATH.matchEntire(url.encodedPath)?.let { it.groupValues[1] }

/** What the track page [page] says [link] plays, or null when it has no title. */
internal fun spotifyGuess(
    page: PageMetadata,
    link: String,
): TrackGuess? {
    val title = page.meta["og:title"]?.ifBlank { null } ?: return null
    val parts =
        page.meta["og:description"]
            .orEmpty()
            .split(SEPARATOR)
            .map(String::trim)
    return TrackGuess(
        title = title,
        artist = parts.firstOrNull()?.ifBlank { null },
        album = parts.getOrNull(1).takeIf { parts.getOrNull(2) == SONG_KIND },
        lengthMillis = page.meta["music:duration"]?.toLongOrNull()?.times(MILLIS_PER_SECOND),
        externalLink = link,
        isArtistGuessed = false,
        source = SOURCE,
    )
}
