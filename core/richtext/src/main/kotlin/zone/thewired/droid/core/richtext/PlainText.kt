package zone.thewired.droid.core.richtext

/** What a [RichNode.LineBreak] becomes, and what separates blocks unless a caller says otherwise. */
private const val NEWLINE = "\n"

/**
 * The text this node shows when images and styling are ignored.
 *
 * A paragraph, list item or heading is its children's text, a code block its
 * text, a quote its blocks' text one per line, a line break a newline, a link or
 * styled run its children's text, a mention its text, a hashtag `#name` and an
 * emoji `:shortcode:`.
 */
public fun RichNode.plainText(): String =
    when (this) {
        is RichNode.Paragraph -> children.plainText(separator = "")
        is RichNode.ListItem -> children.plainText(separator = "")
        is RichNode.Heading -> children.plainText(separator = "")
        RichNode.LineBreak, is RichNode.Quote, is RichNode.CodeBlock -> lineText()
        is RichNode.Text -> text
        is RichNode.Link -> children.plainText(separator = "")
        is RichNode.Mention -> text
        is RichNode.Hashtag, is RichNode.Emoji -> markedText()
        is RichNode.Styled -> children.plainText(separator = "")
    }

/** The text of a node that sets lines apart: a quote's blocks one per line, a code block's lines, else a newline. */
private fun RichNode.lineText(): String =
    if (this is RichNode.Quote) children.plainText() else (this as? RichNode.CodeBlock)?.text ?: NEWLINE

/** The text of a node written with marks around its name: `:shortcode:` for an emoji, `#name` for a hashtag. */
private fun RichNode.markedText(): String =
    if (this is RichNode.Emoji) ":$shortcode:" else "#${(this as RichNode.Hashtag).name}"

/** The plain text of these nodes: each one's [plainText], joined by [separator] (a newline unless given). */
public fun List<RichNode>.plainText(separator: String = NEWLINE): String =
    joinToString(separator = separator) { it.plainText() }
