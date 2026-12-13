package zone.thewired.droid.core.richtext

/** The mark that ends an excerpt that was cut off. */
private const val CUT_MARK = "…"

/** The space that every run of whitespace collapses into. */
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
        val text = contentWarning.ifBlank { RichTextParser.parse(html, emojis).plainText() }
        val collapsed = text.replace(WHITESPACE, SEPARATOR).trim()
        return if (collapsed.length > LENGTH) collapsed.take(LENGTH).trimEnd() + CUT_MARK else collapsed
    }
}
