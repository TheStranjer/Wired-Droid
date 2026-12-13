package zone.thewired.droid.core.ui.richtext

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import zone.thewired.droid.core.richtext.RichNode

/** What separates two blocks: one blank line. */
private const val PARAGRAPH_BREAK = "\n\n"

/** What a [RichNode.LineBreak] turns into, and what separates two list items. */
internal const val LINE_BREAK = "\n"

/** How far each quote level, and each list level after the first, is indented, in sp. */
private const val LIST_INDENT_SP = 16

/** How far the wrapped lines of a list item are set in past its first line, so they line up after the marker. */
private const val MARKER_HANG_SP = 14

/** How far a quoted block's wrapped lines are set in past its first line, to clear the quote bar. */
private const val QUOTE_BAR_HANG_SP = 12

/** How far both the first and the wrapped lines of a code block are set in, in sp. */
private const val CODE_INDENT_SP = 8

/**
 * The deepest list or quote level that is indented further.
 *
 * Deeper levels line up with it, so hostile nesting stays readable.
 */
private const val MAX_INDENTED_DEPTH = 4

/** The prefix of the inline content id of an emoji, followed by its shortcode. */
internal const val EMOJI_ID_PREFIX = "emoji:"

/**
 * Turns [nodes] into one [AnnotatedString] and the custom emoji it needs.
 *
 * Links, mentions and hashtags become clickable link annotations coloured by
 * [styles]; each one calls [onLinkClick] with what was tapped. Styled runs
 * become span styles. The blocks of a quote are indented behind a bar, headings
 * are bold and larger, and code blocks are set in the code face. Emoji
 * become inline content slots; the returned map holds the id of each slot and
 * the address of the image to draw there.
 */
internal fun buildRichText(
    nodes: List<RichNode>,
    styles: RichTextStyles,
    onLinkClick: (RichLink) -> Unit,
): Pair<AnnotatedString, Map<String, String>> {
    val emojis = linkedMapOf<String, String>()
    val writer = RichTextWriter(styles = styles, onLinkClick = onLinkClick, emojis = emojis)
    val blocks = nodes.placed()
    val text =
        buildAnnotatedString {
            blocks.forEachIndexed { index, block ->
                appendTopLevel(block = block, next = blocks.getOrNull(index + 1), writer = writer)
            }
        }
    return text to emojis
}

/** A block to draw and where it sits. */
private data class PlacedBlock(
    /** The block itself, never a quote. */
    val node: RichNode,
    /** How many quotes the block sits in; 0 outside any. */
    val quoteLevel: Int,
)

/** These top-level nodes as the blocks to draw, each with how many quotes it sits in; quotes themselves vanish. */
private fun List<RichNode>.placed(quoteLevel: Int = 0): List<PlacedBlock> =
    flatMap { node ->
        if (node is RichNode.Quote) {
            node.children.placed(quoteLevel + 1)
        } else {
            listOf(PlacedBlock(node, quoteLevel))
        }
    }

/**
 * Appends the top-level [block] with [writer] and what separates it from [next].
 *
 * A list item, heading, code block or quoted block is a paragraph of its own. Its style takes in the
 * first newline after it, because a paragraph ends just after a newline, never
 * in front of one.
 */
private fun AnnotatedString.Builder.appendTopLevel(
    block: PlacedBlock,
    next: PlacedBlock?,
    writer: RichTextWriter,
) {
    val separator = next?.let { separatorBetween(previous = block.node, node = it.node) }.orEmpty()
    val listDepth = (block.node as? RichNode.ListItem)?.depth ?: 0
    val inset = if (block.node is RichNode.CodeBlock) CODE_INDENT_SP else 0
    with(writer) {
        if (block.node.isStyledBlock() || block.quoteLevel > 0) {
            val indent = indentOf(quoteLevel = block.quoteLevel, listDepth = listDepth, inset = inset)
            withStyle(ParagraphStyle(textIndent = indent)) {
                appendPlaced(node = block.node, isQuoted = block.quoteLevel > 0)
                append(separator.take(n = 1))
            }
            append(separator.drop(n = 1))
        } else {
            appendBlock(block.node)
            append(separator)
        }
    }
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

/** Whether this node is a block: a paragraph or one with a style of its own. */
private fun RichNode.isBlock(): Boolean = this is RichNode.Paragraph || isStyledBlock()

/** Whether this node gets a paragraph style even outside a quote: a list item, heading or code block. */
private fun RichNode.isStyledBlock(): Boolean =
    this is RichNode.ListItem || this is RichNode.Heading || this is RichNode.CodeBlock

/**
 * The indent of a block [quoteLevel] quotes deep and, for a list item, [listDepth] lists deep (0 otherwise), with
 * wrapped lines hanging past the quote bar and the list marker, and every line set in by a further [inset] sp.
 */
private fun indentOf(
    quoteLevel: Int,
    listDepth: Int,
    inset: Int,
): TextIndent {
    val level = quoteLevel.coerceAtMost(MAX_INDENTED_DEPTH)
    val depth = listDepth.coerceAtMost(MAX_INDENTED_DEPTH)
    val start = inset + LIST_INDENT_SP * (level + (depth - 1).coerceAtLeast(0))
    val markerHang = if (depth > 0) MARKER_HANG_SP else 0
    val barHang = if (level > 0) QUOTE_BAR_HANG_SP else 0
    return TextIndent(firstLine = start.sp, restLine = (start + markerHang + barHang).sp)
}
