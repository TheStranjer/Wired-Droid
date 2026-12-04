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
private const val SOURCE = "youtube"

/** The host of YouTube's short links, whose path is the video id. */
private const val SHORT_HOST = "youtu.be"

/** The hosts YouTube links use. */
private val YOUTUBE_HOSTS =
    setOf(
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "music.youtube.com",
        SHORT_HOST,
        "www.youtube-nocookie.com",
    )

/** A YouTube video id. */
private val VIDEO_ID = Regex("""[A-Za-z0-9_-]{11}""")

/** The path prefixes that are followed by a video id. */
private val ID_PREFIXES = listOf("/shorts/", "/live/", "/embed/", "/v/")

/** The suffix YouTube gives channels it generates from a label's music data. */
private const val TOPIC_SUFFIX = " - Topic"

/** What YouTube's oEmbed endpoint answers. */
@Serializable
internal data class YouTubeOEmbed(
    /** The video's title. */
    val title: String = "",
    /** The channel's name. */
    @SerialName("author_name") val authorName: String = "",
)

/**
 * Looks up YouTube and YouTube Music links through YouTube's oEmbed endpoint, then the length from the canonical
 * page's microdata, when it states one. The artist is a guess unless the channel is one YouTube made from a
 * label's data (`… - Topic`).
 */
internal class YouTubeLookup(
    http: HttpClient,
    log: LogSink,
) : HttpTrackLookup(http = http, log = log) {
    override val name: String = SOURCE

    override val priority: Int = 10

    override fun handles(url: Url): Boolean = url.host.lowercase() in YOUTUBE_HOSTS && videoId(url) != null

    override suspend fun resolve(url: Url): LookupResult {
        val id = videoId(url) ?: return LookupResult.NotHandled
        val canonical = "https://www.youtube.com/watch?v=$id"
        val address = "https://www.youtube.com/oembed?url=${canonical.encodeURLParameter()}&format=json"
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
        val answer = decodeJson(strategy = YouTubeOEmbed.serializer(), text = text)
        return when {
            answer == null -> LookupResult.Failed(detail = "unreadable oEmbed")
            answer.title.isBlank() -> LookupResult.Failed(detail = "no title")
            else -> LookupResult.Found(answer.toGuess(link))
        }
    }
}

/** The video id in [url], or null when it has none. */
internal fun videoId(url: Url): String? {
    val candidate =
        when {
            url.host.lowercase() == SHORT_HOST -> firstSegment(url.encodedPath.removePrefix("/"))
            url.encodedPath == "/watch" -> url.parameters["v"]
            else -> prefixedId(url.encodedPath)
        }
    return candidate?.takeIf { VIDEO_ID.matches(it) }
}

/** What follows one of the [ID_PREFIXES] in [path], up to the next slash, or null when it starts with none. */
private fun prefixedId(path: String): String? {
    val prefix = ID_PREFIXES.firstOrNull { path.startsWith(it) } ?: return null
    return firstSegment(path.removePrefix(prefix))
}

/** [path] up to its first slash. */
private fun firstSegment(path: String): String = path.substringBefore('/')

/**
 * This answer as a guess for [link]: a Topic channel names the artist; otherwise the title's `Artist - Title`,
 * else the channel, is a guess.
 */
internal fun YouTubeOEmbed.toGuess(link: String): TrackGuess {
    val split = TitleCleaner.splitArtist(title)
    return when {
        authorName.endsWith(TOPIC_SUFFIX) -> {
            TrackGuess(
                title = TitleCleaner.cleanTitle(title),
                artist = TitleCleaner.cleanChannel(authorName),
                externalLink = link,
                source = SOURCE,
            )
        }

        split != null -> {
            TrackGuess(
                title = split.second,
                artist = split.first,
                externalLink = link,
                isArtistGuessed = true,
                source = SOURCE,
            )
        }

        else -> {
            TrackGuess(
                title = TitleCleaner.cleanTitle(title),
                artist = TitleCleaner.cleanChannel(authorName).ifBlank { null },
                externalLink = link,
                isArtistGuessed = true,
                source = SOURCE,
            )
        }
    }
}
