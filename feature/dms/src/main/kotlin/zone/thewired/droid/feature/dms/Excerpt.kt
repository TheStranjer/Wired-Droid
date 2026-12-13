package zone.thewired.droid.feature.dms

import zone.thewired.droid.core.richtext.RichTextParser
import zone.thewired.droid.core.richtext.plainText

/** The most characters of a message that a list row shows. */
internal const val EXCERPT_LENGTH: Int = 100

/** What a truncated excerpt ends with. */
private const val ELLIPSIS = "…"

/** The text of the HTML [html] without markup, whitespace collapsed, cut to [EXCERPT_LENGTH] characters. */
internal fun excerptOf(
    html: String,
    emojis: Map<String, String> = emptyMap(),
): String {
    val text =
        RichTextParser
            .parse(html, emojis)
            .plainText(separator = " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotEmpty() }
            .joinToString(separator = " ")
    return if (text.length <= EXCERPT_LENGTH) text else text.take(EXCERPT_LENGTH - ELLIPSIS.length) + ELLIPSIS
}
