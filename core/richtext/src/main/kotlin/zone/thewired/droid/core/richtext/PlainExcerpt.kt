package zone.thewired.droid.core.richtext

/** The mark that ends an excerpt that was cut off. */
private const val CUT_MARK = "…"

/** The space that stands for a paragraph or a line break when nodes become one line of text. */
private const val SEPARATOR = " "

/** Runs of whitespace, which an excerpt collapses into one space. */
private val WHITESPACE = Regex("""\s+""")

/** Short plain-text previews of posts, for places that cannot draw rich text. */
public object PlainExcerpt {
    /** How many characters an excerpt shows before it is cut off. */
    public const val LENGTH: Int = 140

    /**
     * A one-line plain-text preview: [contentWarning] when it is not blank, so hidden text stays hidden,
     * and otherwise the text of [html] (with [emojis], shortcode to image address, as `:shortcode:`),
     * whitespace collapsed, cut at [LENGTH] characters and ended with `…` when cut.
     */
    public fun from(
        html: String,
        contentWarning: String,
        emojis: Map<String, String>,
    ): String {
        val text = contentWarning.ifBlank { RichTextParser.parse(html, emojis).flatten() }
        val collapsed = text.replace(WHITESPACE, SEPARATOR).trim()
        return if (collapsed.length > LENGTH) collapsed.take(LENGTH).trimEnd() + CUT_MARK else collapsed
    }
}

/** The plain text of these nodes: paragraphs and line breaks become spaces, links show what they say. */
private fun List<RichNode>.flatten(): String = joinToString(separator = "") { it.flatten() }

/** The plain text of this node. */
private fun RichNode.flatten(): String =
    when (this) {
        is RichNode.Paragraph -> children.flatten() + SEPARATOR
        RichNode.LineBreak -> SEPARATOR
        is RichNode.Text -> text
        is RichNode.Link -> children.flatten()
        is RichNode.Mention -> text
        is RichNode.Hashtag -> "#$name"
        is RichNode.Emoji -> ":$shortcode:"
    }
