package zone.thewired.droid.feature.scrobble.lookup

import io.ktor.client.HttpClient
import io.ktor.http.Url
import io.ktor.http.parseUrl
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.trackinfo.HttpTrackLookup
import zone.thewired.droid.core.trackinfo.LookupResult
import zone.thewired.droid.core.trackinfo.PageMetadata
import zone.thewired.droid.core.trackinfo.TitleCleaner
import zone.thewired.droid.core.trackinfo.TrackGuess
import zone.thewired.droid.core.trackinfo.statedLengthMillis
import kotlin.math.roundToLong

/** The lookup's name, in logs and in its guesses. */
private const val SOURCE = "page"

/** The milliseconds in a second, the unit of oEmbed durations. */
private const val MILLIS_PER_SECOND = 1_000.0

/** The Open Graph types that describe one piece of music. */
private val SONG_TYPES = setOf("music.song", "song")

/** The start of an absolute http or https address. */
private val WEB_ADDRESS = Regex("""^https?://[^/?#]""", RegexOption.IGNORE_CASE)

/** What a page's oEmbed answer says, reduced to what a listen needs. */
@Serializable
internal data class PageOEmbed(
    /** The title of what the page shows. */
    val title: String = "",
    /** Who published it. */
    @SerialName("author_name") val authorName: String = "",
    /** How long it plays, in seconds, as a number or as text (Vimeo sends `"duration":62`), or null. */
    val duration: JsonElement? = null,
)

/** The [PageOEmbed.duration] in milliseconds, or null when absent, not a number or not positive. */
internal fun PageOEmbed.durationMillis(): Long? =
    (duration as? JsonPrimitive)
        ?.content
        ?.toDoubleOrNull()
        ?.takeIf { it > 0 }
        ?.let { (it * MILLIS_PER_SECOND).roundToLong() }

/**
 * The last resort for any web page: a JSON-LD recording if the page states one, else its oEmbed answer,
 * else its Open Graph title. Only a stated recording names the artist for sure. The length comes from the
 * oEmbed answer when it states one, else from the page.
 */
internal class PageLookup(
    http: HttpClient,
    log: LogSink,
) : HttpTrackLookup(http = http, log = log) {
    override val name: String = SOURCE

    override val priority: Int = 1000

    override fun handles(url: Url): Boolean = true

    override suspend fun resolve(url: Url): LookupResult {
        val link = url.toString()
        val html = fetchText(link) ?: return LookupResult.Failed(detail = "no page")
        val page = PageMetadata.parse(html)
        val guess = page.recording?.toGuess(link) ?: fromOEmbed(page = page, link = link) ?: page.openGraphGuess(link)
        return guess?.let { LookupResult.Found(it) } ?: LookupResult.Failed(detail = "nothing about music")
    }

    /**
     * A guess from the page's oEmbed answer, or null when it names none or the answer has no title. The page may
     * name any text as its answer's address, so only a readable absolute web address is asked.
     */
    private suspend fun fromOEmbed(
        page: PageMetadata,
        link: String,
    ): TrackGuess? {
        val address = page.oEmbedLink?.takeIf { WEB_ADDRESS.containsMatchIn(it) && parseUrl(it) != null } ?: return null
        val answer = fetchText(address)?.let { decodeJson(strategy = PageOEmbed.serializer(), text = it) }
        return if (answer == null || answer.title.isBlank()) {
            null
        } else {
            answer.toGuess(link = link, lengthMillis = answer.durationMillis() ?: page.statedLengthMillis())
        }
    }
}

/** This stated recording as a guess for [link]; the page names the artist, so nothing is guessed. */
internal fun PageMetadata.Recording.toGuess(link: String): TrackGuess =
    TrackGuess(
        title = name,
        artist = artist,
        album = album,
        lengthMillis = lengthMillis,
        externalLink = link,
        source = SOURCE,
    )

/** This answer as a guess for [link]: the title's `Artist - Title`, else the publisher as the artist. */
internal fun PageOEmbed.toGuess(
    link: String,
    lengthMillis: Long?,
): TrackGuess {
    val split = TitleCleaner.splitArtist(title)
    return TrackGuess(
        title = split?.second ?: TitleCleaner.cleanTitle(title),
        artist = split?.first ?: TitleCleaner.cleanChannel(authorName).ifBlank { null },
        lengthMillis = lengthMillis,
        externalLink = link,
        isArtistGuessed = true,
        source = SOURCE,
    )
}

/**
 * A guess for [link] from the page's Open Graph tags, or null unless it has a title and either says it is a song
 * or its title reads `Artist - Title`.
 */
internal fun PageMetadata.openGraphGuess(link: String): TrackGuess? {
    val ogTitle = meta["og:title"]?.takeIf { it.isNotBlank() } ?: return null
    val split = TitleCleaner.splitArtist(ogTitle)
    if (split == null && meta["og:type"] !in SONG_TYPES) return null
    return TrackGuess(
        title = split?.second ?: TitleCleaner.cleanTitle(ogTitle),
        artist = split?.first,
        lengthMillis = statedLengthMillis(),
        externalLink = link,
        isArtistGuessed = split != null,
        source = SOURCE,
    )
}
