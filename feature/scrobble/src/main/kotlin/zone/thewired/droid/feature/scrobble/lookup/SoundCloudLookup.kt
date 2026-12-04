package zone.thewired.droid.feature.scrobble.lookup

import io.ktor.client.HttpClient
import io.ktor.http.Url
import io.ktor.http.encodeURLParameter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.trackinfo.HttpTrackLookup
import zone.thewired.droid.core.trackinfo.LookupResult
import zone.thewired.droid.core.trackinfo.TitleCleaner
import zone.thewired.droid.core.trackinfo.TrackGuess

/** The lookup's name, in logs and in its guesses. */
private const val SOURCE = "soundcloud"

/** The hosts SoundCloud track links use; its short links are left to the generic page lookup. */
private val SOUNDCLOUD_HOSTS = setOf("soundcloud.com", "www.soundcloud.com", "m.soundcloud.com")

/** The second path segments that name a part of a profile rather than a track. */
private val RESERVED_SECOND_SEGMENTS =
    setOf(
        "sets",
        "likes",
        "tracks",
        "albums",
        "reposts",
        "followers",
        "following",
        "popular-tracks",
        "comments",
    )

/** What SoundCloud's oEmbed endpoint answers. */
@Serializable
internal data class SoundCloudOEmbed(
    /** The track's title, usually followed by ` by ` and the uploader's name. */
    val title: String = "",
    /** The uploader's name. */
    @SerialName("author_name") val authorName: String = "",
)

/**
 * Looks up SoundCloud track links through SoundCloud's oEmbed endpoint, then the length from the canonical
 * page's microdata, when it states one. The artist is a guess because the uploader may be a label or someone
 * re-uploading.
 */
internal class SoundCloudLookup(
    http: HttpClient,
    log: LogSink,
) : HttpTrackLookup(http = http, log = log) {
    override val name: String = SOURCE

    override val priority: Int = 10

    override fun handles(url: Url): Boolean =
        url.host.lowercase() in SOUNDCLOUD_HOSTS && soundCloudTrackPath(url) != null

    override suspend fun resolve(url: Url): LookupResult {
        val path = soundCloudTrackPath(url) ?: return LookupResult.NotHandled
        val canonical = "https://soundcloud.com$path"
        val address = "https://soundcloud.com/oembed?format=json&url=${canonical.encodeURLParameter()}"
        val text = fetchText(address) ?: return LookupResult.Failed(detail = "no oEmbed answer")
        val result = read(text = text, link = canonical)
        return if (result is LookupResult.Found) {
            LookupResult.Found(result.guess.withPageLength { fetchText(it) })
        } else {
            result
        }
    }

    /** What the oEmbed answer [text] says [link] plays. */
    private fun read(
        text: String,
        link: String,
    ): LookupResult {
        val answer = decodeJson(strategy = SoundCloudOEmbed.serializer(), text = text)
        return when {
            answer == null -> LookupResult.Failed(detail = "unreadable oEmbed")
            answer.title.isBlank() -> LookupResult.Failed(detail = "no title")
            else -> LookupResult.Found(answer.toGuess(link))
        }
    }
}

/** The `/user/track` path of [url], without a trailing slash, or null when its path is not a track's. */
internal fun soundCloudTrackPath(url: Url): String? {
    val path = url.encodedPath.removeSuffix("/")
    val segments = path.removePrefix("/").split('/')
    val isTrack = segments.size == 2 && segments.none { it.isEmpty() } && segments.last() !in RESERVED_SECOND_SEGMENTS
    return path.takeIf { isTrack }
}

/** This answer as a guess for [link]: the title without its ` by uploader` ending, the uploader as the artist. */
internal fun SoundCloudOEmbed.toGuess(link: String): TrackGuess {
    val track = if (authorName.isBlank()) title else title.removeSuffix(" by $authorName")
    return TrackGuess(
        title = TitleCleaner.cleanTitle(track),
        artist = authorName.ifBlank { null },
        externalLink = link,
        isArtistGuessed = true,
        source = SOURCE,
    )
}
