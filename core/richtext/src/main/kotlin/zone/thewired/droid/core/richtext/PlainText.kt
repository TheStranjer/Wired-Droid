package zone.thewired.droid.core.richtext

/** What a [RichNode.LineBreak] becomes, and what separates blocks unless a caller says otherwise. */
private const val NEWLINE = "\n"

/**
 * The text this node shows when images and styling are ignored.
 *
 * A paragraph or list item is its children's text, a quote its blocks' text one
 * per line, a line break a newline, a link or styled run its children's text, a
 * mention its text, a hashtag `#name` and an emoji `:shortcode:`.
 */
public fun RichNode.plainText(): String =
    when (this) {
        is RichNode.Paragraph -> children.plainText(separator = "")
        is RichNode.ListItem -> children.plainText(separator = "")
        RichNode.LineBreak, is RichNode.Quote -> lineText()
        is RichNode.Text -> text
        is RichNode.Link -> children.plainText(separator = "")
        is RichNode.Mention -> text
        is RichNode.Hashtag -> "#$name"
        is RichNode.Emoji -> ":$shortcode:"
        is RichNode.Styled -> children.plainText(separator = "")
    }

/** The text of a node that sets lines apart: a quote's blocks one per line, and for a line break just the newline. */
private fun RichNode.lineText(): String = if (this is RichNode.Quote) children.plainText() else NEWLINE

/** The plain text of these nodes: each one's [plainText], joined by [separator] (a newline unless given). */
public fun List<RichNode>.plainText(separator: String = NEWLINE): String =
    joinToString(separator = separator) { it.plainText() }
