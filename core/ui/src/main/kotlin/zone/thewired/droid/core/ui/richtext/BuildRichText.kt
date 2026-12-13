package zone.thewired.droid.core.ui.richtext

import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import zone.thewired.droid.core.richtext.ListMarker
import zone.thewired.droid.core.richtext.RichNode
import zone.thewired.droid.core.richtext.plainText

/** What separates two blocks: one blank line. */
private const val PARAGRAPH_BREAK = "\n\n"

/** What a [RichNode.LineBreak] turns into, and what separates two list items. */
private const val LINE_BREAK = "\n"

/** What stands before an item of an unordered list. */
private const val BULLET = "• "

/** What follows the number of an item of an ordered list. */
private const val NUMBER_SUFFIX = ". "

/** How far each list level after the first is indented, in sp. */
private const val LIST_INDENT_SP = 16

/** How far the wrapped lines of a list item are set in past its first line, so they line up after the marker. */
private const val MARKER_HANG_SP = 14

/**
 * The deepest list level that is indented further.
 *
 * Deeper levels line up with it, so hostile nesting stays readable.
 */
private const val MAX_INDENTED_DEPTH = 4

/** The prefix of the inline content id of an emoji, followed by its shortcode. */
internal const val EMOJI_ID_PREFIX = "emoji:"

/**
 * Turns [nodes] into one [AnnotatedString] and the custom emoji it needs.
 *
 * Links, mentions and hashtags become clickable link annotations coloured
 * [linkColor]; each one calls [onLinkClick] with what was tapped. Emoji become
 * inline content slots; the returned map holds the id of each slot and the
 * address of the image to draw there.
 */
internal fun buildRichText(
    nodes: List<RichNode>,
    linkColor: Color,
    onLinkClick: (RichLink) -> Unit,
): Pair<AnnotatedString, Map<String, String>> {
    val emojis = linkedMapOf<String, String>()
    val text =
        buildAnnotatedString {
            nodes.forEachIndexed { index, node ->
                appendTopLevel(
                    node = node,
                    next = nodes.getOrNull(index + 1),
                    linkColor = linkColor,
                    onLinkClick = onLinkClick,
                    emojis = emojis,
                )
            }
        }
    return text to emojis
}

/**
 * Appends the top-level [node] and what separates it from [next].
 *
 * A list item is a paragraph of its own. Its style takes in the first newline
 * after it, because a paragraph ends just after a newline, never in front of one.
 */
private fun AnnotatedString.Builder.appendTopLevel(
    node: RichNode,
    next: RichNode?,
    linkColor: Color,
    onLinkClick: (RichLink) -> Unit,
    emojis: MutableMap<String, String>,
) {
    val separator = next?.let { separatorBetween(previous = node, node = it) }.orEmpty()
    if (node is RichNode.ListItem) {
        withStyle(node.paragraphStyle()) {
            appendNode(node = node, linkColor = linkColor, onLinkClick = onLinkClick, emojis = emojis)
            append(separator.take(n = 1))
        }
        append(separator.drop(n = 1))
    } else {
        appendNode(node = node, linkColor = linkColor, onLinkClick = onLinkClick, emojis = emojis)
        append(separator)
    }
}

/** Appends [node] and everything inside it, recording emoji in [emojis]. */
private fun AnnotatedString.Builder.appendNode(
    node: RichNode,
    linkColor: Color,
    onLinkClick: (RichLink) -> Unit,
    emojis: MutableMap<String, String>,
) {
    when (node) {
        is RichNode.Paragraph -> {
            appendNodes(nodes = node.children, linkColor = linkColor, onLinkClick = onLinkClick, emojis = emojis)
        }

        is RichNode.ListItem -> {
            withStyle(SpanStyle(color = linkColor)) { append(node.marker.prefix()) }
            appendNodes(nodes = node.children, linkColor = linkColor, onLinkClick = onLinkClick, emojis = emojis)
        }

        RichNode.LineBreak -> {
            append(LINE_BREAK)
        }

        is RichNode.Text -> {
            append(node.text)
        }

        is RichNode.Link -> {
            appendLink(
                text = node.plainText(),
                link = RichLink.Url(node.url),
                linkColor = linkColor,
                onLinkClick = onLinkClick,
            )
        }

        is RichNode.Mention -> {
            appendLink(
                text = node.text,
                link = RichLink.Mention(url = node.url, text = node.text),
                linkColor = linkColor,
                onLinkClick = onLinkClick,
            )
        }

        is RichNode.Hashtag -> {
            appendLink(
                text = node.plainText(),
                link = RichLink.Hashtag(name = node.name, url = node.url),
                linkColor = linkColor,
                onLinkClick = onLinkClick,
            )
        }

        is RichNode.Emoji -> {
            emojis[EMOJI_ID_PREFIX + node.shortcode] = node.url
            appendInlineContent(id = EMOJI_ID_PREFIX + node.shortcode, alternateText = node.plainText())
        }
    }
}

/** Appends each of [nodes] with nothing between them, recording emoji in [emojis]. */
private fun AnnotatedString.Builder.appendNodes(
    nodes: List<RichNode>,
    linkColor: Color,
    onLinkClick: (RichLink) -> Unit,
    emojis: MutableMap<String, String>,
) {
    nodes.forEach { appendNode(node = it, linkColor = linkColor, onLinkClick = onLinkClick, emojis = emojis) }
}

/** What goes between [previous] and [node]: a newline between two list items, a blank line around other blocks. */
private fun separatorBetween(
    previous: RichNode,
    node: RichNode,
): String =
    when {
        previous is RichNode.ListItem && node is RichNode.ListItem -> LINE_BREAK
        previous.isBlock() || node.isBlock() -> PARAGRAPH_BREAK
        else -> ""
    }

/** Whether this node is a block: a paragraph or a list item. */
private fun RichNode.isBlock(): Boolean = this is RichNode.Paragraph || this is RichNode.ListItem

/** The paragraph style of this list item: indented by its depth, wrapped lines hanging under its text. */
private fun RichNode.ListItem.paragraphStyle(): ParagraphStyle {
    val start = (depth.coerceAtMost(MAX_INDENTED_DEPTH) - 1) * LIST_INDENT_SP
    return ParagraphStyle(textIndent = TextIndent(firstLine = start.sp, restLine = (start + MARKER_HANG_SP).sp))
}

/** What is written before the text of an item with this marker. */
private fun ListMarker.prefix(): String =
    when (this) {
        ListMarker.Bullet -> BULLET
        is ListMarker.Number -> "$value$NUMBER_SUFFIX"
    }

/** Appends [text] as a clickable span that reports [link] to [onLinkClick]. */
private fun AnnotatedString.Builder.appendLink(
    text: String,
    link: RichLink,
    linkColor: Color,
    onLinkClick: (RichLink) -> Unit,
) {
    val annotation =
        LinkAnnotation.Clickable(
            tag = text,
            styles = TextLinkStyles(SpanStyle(color = linkColor)),
        ) { onLinkClick(link) }
    withLink(annotation) { append(text) }
}
