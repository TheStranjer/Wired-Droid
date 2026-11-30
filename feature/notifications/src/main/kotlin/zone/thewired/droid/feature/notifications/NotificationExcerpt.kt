package zone.thewired.droid.feature.notifications

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.richtext.RichNode
import zone.thewired.droid.core.richtext.RichTextParser

/** How many characters of a post an excerpt shows before it is cut off. */
internal const val EXCERPT_LENGTH = 140

/** The mark that ends an excerpt that was cut off. */
private const val CUT_MARK = "…"

/** The space that stands for a paragraph or a line break when nodes become one line of text. */
private const val SEPARATOR = " "

/** Runs of whitespace, which an excerpt collapses into one space. */
private val WHITESPACE = Regex("""\s+""")

/**
 * A short plain-text preview of this post: its content warning when it has one, so hidden text stays
 * hidden, and otherwise the first [EXCERPT_LENGTH] characters of its text, ending in `…` when cut.
 */
internal fun Post.excerpt(): String {
    val text =
        spoilerText.ifBlank {
            RichTextParser.parse(content, emojis.associate { it.shortcode to it.url }).flatten()
        }
    val collapsed = text.replace(WHITESPACE, SEPARATOR).trim()
    return if (collapsed.length > EXCERPT_LENGTH) collapsed.take(EXCERPT_LENGTH).trimEnd() + CUT_MARK else collapsed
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
