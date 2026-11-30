package zone.thewired.droid.feature.dms

import zone.thewired.droid.core.richtext.RichNode
import zone.thewired.droid.core.richtext.RichTextParser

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
            .joinToString(separator = " ") { it.plainText() }
            .split(Regex("""\s+"""))
            .filter { it.isNotEmpty() }
            .joinToString(separator = " ")
    return if (text.length <= EXCERPT_LENGTH) text else text.take(EXCERPT_LENGTH - ELLIPSIS.length) + ELLIPSIS
}

/** The text this node shows; line breaks and paragraph ends become spaces. */
private fun RichNode.plainText(): String =
    when (this) {
        is RichNode.Paragraph -> children.joinToString(separator = "") { it.plainText() }
        RichNode.LineBreak -> " "
        is RichNode.Text -> text
        is RichNode.Link -> children.joinToString(separator = "") { it.plainText() }
        is RichNode.Mention -> text
        is RichNode.Hashtag -> "#$name"
        is RichNode.Emoji -> ":$shortcode:"
    }
