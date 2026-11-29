package zone.thewired.droid.core.ui.richtext

import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import zone.thewired.droid.core.richtext.RichNode

/** What separates two paragraphs: one blank line. */
private const val PARAGRAPH_BREAK = "\n\n"

/** What a [RichNode.LineBreak] turns into. */
private const val LINE_BREAK = "\n"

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
                val isBlockBoundary = node is RichNode.Paragraph || nodes.getOrNull(index - 1) is RichNode.Paragraph
                if (index > 0 && isBlockBoundary) append(PARAGRAPH_BREAK)
                appendNode(node = node, linkColor = linkColor, onLinkClick = onLinkClick, emojis = emojis)
            }
        }
    return text to emojis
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
            node.children.forEach {
                appendNode(node = it, linkColor = linkColor, onLinkClick = onLinkClick, emojis = emojis)
            }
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

/** The text [this] shows when images and styling are ignored. */
private fun RichNode.plainText(): String =
    when (this) {
        is RichNode.Paragraph -> children.joinToString(separator = "") { it.plainText() }
        RichNode.LineBreak -> LINE_BREAK
        is RichNode.Text -> text
        is RichNode.Link -> children.joinToString(separator = "") { it.plainText() }
        is RichNode.Mention -> text
        is RichNode.Hashtag -> "#$name"
        is RichNode.Emoji -> ":$shortcode:"
    }
