package zone.thewired.droid.core.trackinfo

import kotlin.math.roundToLong

/** The `type` of a link to a page's JSON oEmbed answer. */
private const val OEMBED_TYPE = "application/json+oembed"

/** The milliseconds in a day. */
private const val MILLIS_PER_DAY = 86_400_000.0

/** The milliseconds in an hour. */
private const val MILLIS_PER_HOUR = 3_600_000.0

/** The milliseconds in a minute. */
private const val MILLIS_PER_MINUTE = 60_000.0

/** The milliseconds in a second. */
private const val MILLIS_PER_SECOND = 1_000.0

/** The milliseconds in each unit [ISO_DURATION] captures, in the order of its groups. */
private val MILLIS_PER_UNIT = listOf(MILLIS_PER_DAY, MILLIS_PER_HOUR, MILLIS_PER_MINUTE, MILLIS_PER_SECOND)

/** An ISO 8601 duration of days, hours, minutes and seconds; the `T` may be left out. */
private val ISO_DURATION =
    Regex("""^P(?:(\d+)D)?T?(?:(\d+)H)?(?:(\d+)M)?(?:(\d+(?:\.\d+)?)S)?$""", RegexOption.IGNORE_CASE)

/** What a web page's head says about it, read by [PageMetadata.parse]. */
public data class PageMetadata(
    /**
     * The `content` of each `<meta>` tag by its `property`, `name` or `itemprop` (in that order of preference),
     * lowercased; the first of a key wins.
     */
    val meta: Map<String, String>,
    /** The first `MusicRecording` in the page's JSON-LD, or null when there is none. */
    val recording: Recording?,
    /** The address of the page's JSON oEmbed answer, or null when it names none. */
    val oEmbedLink: String?,
) {
    /** A schema.org `MusicRecording`, reduced to what a listen needs. */
    public data class Recording(
        /** The recording's `name`. */
        val name: String,
        /** The `byArtist` name, or null. */
        val artist: String?,
        /** The `inAlbum` name, or null. */
        val album: String?,
        /** The `duration` in milliseconds, or null when absent or unreadable. */
        val lengthMillis: Long?,
    )

    /** Reads page metadata. */
    public companion object {
        /** The metadata of the page [html]; anything unreadable is left out, never thrown. */
        public fun parse(html: String): PageMetadata =
            PageMetadata(
                meta = metaOf(html),
                recording = recordingOf(html),
                oEmbedLink = oEmbedLinkOf(html),
            )
    }
}

/**
 * The length of what this page plays, in milliseconds, as the page states it, or null when it states none.
 * Checked in order: the JSON-LD recording's `duration`; `music:duration` (seconds); `video:duration`, then
 * `og:video:duration` (seconds); the microdata `duration` (ISO 8601). Zero, negative and unreadable values
 * count as unstated.
 */
public fun PageMetadata.statedLengthMillis(): Long? =
    recording?.lengthMillis?.takeIf { it > 0 }
        ?: secondsAsMillis(meta["music:duration"])
        ?: secondsAsMillis(meta["video:duration"])
        ?: secondsAsMillis(meta["og:video:duration"])
        ?: meta["duration"]?.let { parseIsoDuration(it.trim()) }?.takeIf { it > 0 }

/** [text], an ISO 8601 duration such as `PT3M35S` or `P00H03M35S`, in milliseconds; null when unreadable. */
public fun parseIsoDuration(text: String): Long? {
    val match = ISO_DURATION.matchEntire(text) ?: return null
    val parts = match.groupValues.drop(1)
    if (parts.all { it.isEmpty() }) return null
    return parts
        .zip(MILLIS_PER_UNIT)
        .sumOf { (count, millis) -> (count.toDoubleOrNull() ?: 0.0) * millis }
        .roundToLong()
}

/** The `<meta>` tags of [html] that have both a key and a `content`; the first of a key wins. */
private fun metaOf(html: String): Map<String, String> {
    val meta = mutableMapOf<String, String>()
    for (attributes in tagAttributes(html = html, tag = "meta")) {
        val key = (attributes["property"] ?: attributes["name"] ?: attributes["itemprop"])?.lowercase()
        val content = attributes["content"]
        if (key != null && content != null && key !in meta) meta[key] = content
    }
    return meta
}

/**
 * [text], a number of seconds such as `214` or `214.5`, in milliseconds; null when absent, unreadable or not
 * positive.
 */
private fun secondsAsMillis(text: String?): Long? =
    text
        ?.trim()
        ?.toDoubleOrNull()
        ?.takeIf { it > 0 }
        ?.let { (it * MILLIS_PER_SECOND).roundToLong() }

/** The `href` of the first alternate link of [html] that points at a JSON oEmbed answer, or null. */
private fun oEmbedLinkOf(html: String): String? {
    val link =
        tagAttributes(html = html, tag = "link").firstOrNull { attributes ->
            attributes["rel"].orEmpty().contains(other = "alternate", ignoreCase = true) &&
                attributes["type"].equals(other = OEMBED_TYPE, ignoreCase = true)
        }
    return link?.get("href")
}
