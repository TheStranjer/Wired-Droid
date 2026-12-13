package zone.thewired.droid.core.richtext

/** What a [RichNode.LineBreak] becomes, and what separates blocks unless a caller says otherwise. */
private const val NEWLINE = "\n"

/**
 * The text this node shows when images and styling are ignored: a paragraph or list item is its children's text, a line
 * break a newline, a link or styled run its children's text, a mention its text, a hashtag `#name` and an emoji
 * `:shortcode:`.
 */
public fun RichNode.plainText(): String =
    when (this) {
        is RichNode.Paragraph -> children.plainText(separator = "")
        is RichNode.ListItem -> children.plainText(separator = "")
        RichNode.LineBreak -> NEWLINE
        is RichNode.Text -> text
        is RichNode.Link -> children.plainText(separator = "")
        is RichNode.Mention -> text
        is RichNode.Hashtag -> "#$name"
        is RichNode.Emoji -> ":$shortcode:"
        is RichNode.Styled -> children.plainText(separator = "")
    }

/** The plain text of these nodes: each one's [plainText], joined by [separator] (a newline unless given). */
public fun List<RichNode>.plainText(separator: String = NEWLINE): String =
    joinToString(separator = separator) { it.plainText() }
