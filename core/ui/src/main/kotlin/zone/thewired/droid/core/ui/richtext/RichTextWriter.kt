package zone.thewired.droid.core.ui.richtext

import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import zone.thewired.droid.core.richtext.InlineStyle
import zone.thewired.droid.core.richtext.ListMarker
import zone.thewired.droid.core.richtext.RichNode
import zone.thewired.droid.core.richtext.plainText

/** What stands before an item of an unordered list. */
private const val BULLET = "• "

/** What follows the number of an item of an ordered list. */
private const val NUMBER_SUFFIX = ". "

/** What stands before the first line of a quoted block. */
private const val QUOTE_BAR = "│ "

/** The deepest heading level set in the major size. */
private const val MAJOR_HEADING_LEVELS = 2

/** How large a major heading is, relative to the text around it. */
private const val MAJOR_HEADING_SIZE = 1.25f

/** How large any other heading is, relative to the text around it. */
private const val MINOR_HEADING_SIZE = 1.1f

/**
 * Writes rich-text nodes into an [AnnotatedString], set in [styles].
 *
 * Each link calls [onLinkClick] with what was tapped, and each custom emoji is
 * recorded in [emojis] under the id of its inline content slot.
 */
internal class RichTextWriter(
    private val styles: RichTextStyles,
    private val onLinkClick: (RichLink) -> Unit,
    private val emojis: MutableMap<String, String>,
) {
    /** Appends the block [node], behind the quote bar in the link colour when [isQuoted]. */
    fun AnnotatedString.Builder.appendPlaced(
        node: RichNode,
        isQuoted: Boolean,
    ) {
        if (isQuoted) withStyle(SpanStyle(color = styles.linkColor)) { append(QUOTE_BAR) }
        appendBlock(node)
    }

    /** Appends [node] and everything inside it as a block; an inline node is written as it is. */
    fun AnnotatedString.Builder.appendBlock(node: RichNode) {
        when (node) {
            is RichNode.Paragraph -> appendChildren(node.children)

            is RichNode.ListItem -> appendListItem(node)

            is RichNode.Quote -> appendChildren(node.children)

            is RichNode.Heading -> appendHeading(node, styles) { appendChildren(node.children) }

            is RichNode.CodeBlock -> appendCodeBlock(node, styles)

            RichNode.LineBreak,
            is RichNode.Text,
            is RichNode.Link,
            is RichNode.Mention,
            is RichNode.Hashtag,
            is RichNode.Emoji,
            is RichNode.Styled,
            -> appendInline(node)
        }
    }

    /** Appends [node] and everything inside it as part of the current line; a block is handed to [appendBlock]. */
    fun AnnotatedString.Builder.appendInline(node: RichNode) {
        when (node) {
            RichNode.LineBreak -> append(LINE_BREAK)

            is RichNode.Text -> append(node.text)

            is RichNode.Link -> appendLink(text = node.plainText(), link = RichLink.Url(node.url))

            is RichNode.Mention -> appendMention(node)

            is RichNode.Hashtag -> appendHashtag(node)

            is RichNode.Emoji -> appendEmoji(node)

            is RichNode.Styled -> appendStyled(node)

            is RichNode.Paragraph,
            is RichNode.ListItem,
            is RichNode.Quote,
            is RichNode.Heading,
            is RichNode.CodeBlock,
            -> appendBlock(node)
        }
    }

    /** Appends each of [nodes] with nothing between them. */
    private fun AnnotatedString.Builder.appendChildren(nodes: List<RichNode>) {
        nodes.forEach { appendInline(it) }
    }

    /** Appends the marker of [item] in the link colour, then its content. */
    private fun AnnotatedString.Builder.appendListItem(item: RichNode.ListItem) {
        withStyle(SpanStyle(color = styles.linkColor)) { append(item.marker.prefix()) }
        appendChildren(item.children)
    }

    /** Appends the content of [run] in its style; the styles of nested runs add up. */
    private fun AnnotatedString.Builder.appendStyled(run: RichNode.Styled) {
        withStyle(run.style.spanStyle(styles.codeFontFamily)) { appendChildren(run.children) }
    }

    /** Appends [mention] as a link to the account. */
    private fun AnnotatedString.Builder.appendMention(mention: RichNode.Mention) {
        appendLink(text = mention.text, link = RichLink.Mention(url = mention.url, text = mention.text))
    }

    /** Appends [hashtag] as a link to the tag. */
    private fun AnnotatedString.Builder.appendHashtag(hashtag: RichNode.Hashtag) {
        appendLink(text = hashtag.plainText(), link = RichLink.Hashtag(name = hashtag.name, url = hashtag.url))
    }

    /** Appends the inline content slot of [emoji] and records its image. */
    private fun AnnotatedString.Builder.appendEmoji(emoji: RichNode.Emoji) {
        val id = EMOJI_ID_PREFIX + emoji.shortcode
        emojis[id] = emoji.url
        appendInlineContent(id = id, alternateText = emoji.plainText())
    }

    /** Appends [text] as a clickable span that reports [link] to [onLinkClick]. */
    private fun AnnotatedString.Builder.appendLink(
        text: String,
        link: RichLink,
    ) {
        val annotation =
            LinkAnnotation.Clickable(
                tag = text,
                styles = TextLinkStyles(SpanStyle(color = styles.linkColor)),
            ) { onLinkClick(link) }
        withLink(annotation) { append(text) }
    }
}

/** Appends [heading] in bold, the heading face and the size of its level; [content] writes its text. */
internal fun AnnotatedString.Builder.appendHeading(
    heading: RichNode.Heading,
    styles: RichTextStyles,
    content: AnnotatedString.Builder.() -> Unit,
) {
    val size = if (heading.level <= MAJOR_HEADING_LEVELS) MAJOR_HEADING_SIZE else MINOR_HEADING_SIZE
    val style = SpanStyle(fontWeight = FontWeight.Bold, fontFamily = styles.headingFontFamily, fontSize = size.em)
    withStyle(style) { content() }
}

/** Appends the text of [code] in the code face on the code background. */
internal fun AnnotatedString.Builder.appendCodeBlock(
    code: RichNode.CodeBlock,
    styles: RichTextStyles,
) {
    val style = SpanStyle(fontFamily = styles.codeFontFamily, background = styles.codeBackground)
    withStyle(style) { append(code.text) }
}

/** What is written before the text of an item with this marker. */
internal fun ListMarker.prefix(): String =
    when (this) {
        ListMarker.Bullet -> BULLET
        is ListMarker.Number -> "$value$NUMBER_SUFFIX"
    }

/** The span style of this inline style; [codeFontFamily] is the face of inline code. */
internal fun InlineStyle.spanStyle(codeFontFamily: FontFamily?): SpanStyle =
    when (this) {
        InlineStyle.Bold -> SpanStyle(fontWeight = FontWeight.Bold)
        InlineStyle.Italic -> SpanStyle(fontStyle = FontStyle.Italic)
        InlineStyle.Underline -> SpanStyle(textDecoration = TextDecoration.Underline)
        InlineStyle.Strikethrough -> SpanStyle(textDecoration = TextDecoration.LineThrough)
        InlineStyle.Code -> SpanStyle(fontFamily = codeFontFamily)
    }
