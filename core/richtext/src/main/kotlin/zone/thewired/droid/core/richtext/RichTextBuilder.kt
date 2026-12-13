package zone.thewired.droid.core.richtext

import zone.thewired.droid.core.richtext.RichNode.Emoji
import zone.thewired.droid.core.richtext.RichNode.LineBreak
import zone.thewired.droid.core.richtext.RichNode.ListItem
import zone.thewired.droid.core.richtext.RichNode.Paragraph
import zone.thewired.droid.core.richtext.RichNode.Quote
import zone.thewired.droid.core.richtext.RichNode.Styled
import zone.thewired.droid.core.richtext.RichNode.Text

/** A single space. */
private const val SPACE = " "

/** What HTML collapses; a no-break space is not part of it. */
private val WHITESPACE = Regex("""[ \t\n\r\f]+""")

/** `:shortcode:`, capturing the shortcode. */
private val SHORTCODE = Regex(":([A-Za-z0-9_+.-]+):")

/**
 * Collects inline nodes into paragraphs, list items and quotes, collapsing
 * whitespace the way HTML does and merging adjacent text.
 */
internal class RichTextBuilder(
    private val emojis: Map<String, String>,
) {
    /** The blocks finished so far: those of the post, then those of each quote open inside it. */
    private val blockLists = mutableListOf(mutableListOf<RichNode>())

    /** The list finished blocks are added to: the post's, or the innermost open quote's. */
    private val blocks: MutableList<RichNode> get() = blockLists.last()

    /** The open paragraph's nodes, then those of each link or styled run being collected inside it. */
    private val lists = mutableListOf(mutableListOf<RichNode>())

    /** The inline list nodes are added to: the open paragraph, or the children of a link or styled run. */
    private val current: MutableList<RichNode> get() = lists.last()

    /** How many `pre` or `code` elements are open; their text is kept as is. */
    private var preformattedDepth = 0

    /** Whether the next collapsible text would start with a space HTML would not show. */
    private var isAtSpace = true

    /** How many lists deep the list item the open paragraph belongs to sits. */
    private var itemDepth = 0

    /** The marker of the list item the open paragraph belongs to, or null when it is a plain paragraph. */
    private var itemMarker: ListMarker? = null

    /** Whether inline children are being collected, for a link or a styled run. */
    private val isCollecting: Boolean get() = lists.size > 1

    /** Adds [text], splitting out the known emoji and collapsing whitespace. */
    fun addText(text: String) {
        val isPreformatted = preformattedDepth > 0
        val collapsed = if (isPreformatted) text else text.collapsed()
        collapsed.splitEmojis(emojis).forEach(::addNode)
    }

    /** Ends the open paragraph; the next one is a list item [depth] lists deep behind [marker]. Ignored collecting. */
    fun startListItem(
        depth: Int,
        marker: ListMarker,
    ) {
        if (isCollecting) return
        endParagraph()
        itemDepth = depth
        itemMarker = marker
    }

    /** Ends the open list item, so what follows is a plain paragraph again; ignored while collecting. */
    fun finishListItem() {
        if (isCollecting) return
        endParagraph()
        itemMarker = null
    }

    /** Ends the open paragraph, if any, so the next inline content starts a new one. */
    fun endParagraph() {
        if (isCollecting) return
        current.trimTrailingSpace()
        if (current.isNotEmpty()) {
            blocks += current.toList().toBlock(marker = itemMarker, depth = itemDepth)
            itemMarker = null
        }
        current.clear()
        isAtSpace = true
    }

    /** Runs [block] and adds the blocks it made as one [RichNode.Quote]; inside collected children it just runs it. */
    fun quote(block: () -> Unit) {
        if (isCollecting) {
            block()
            return
        }
        endParagraph()
        blockLists.add(mutableListOf())
        block()
        endParagraph()
        val quoted = blockLists.removeAt(blockLists.lastIndex)
        if (quoted.isNotEmpty()) blocks += Quote(children = quoted)
    }

    /** Runs [block], keeping the whitespace of the text it adds as is. */
    fun preformatted(block: () -> Unit) {
        preformattedDepth++
        block()
        preformattedDepth--
    }

    /** Runs [block] and adds what it added as one [RichNode.Styled] of [style]; nothing when it added nothing. */
    fun styled(
        style: InlineStyle,
        block: () -> Unit,
    ) {
        val children = collect(block)
        if (children.isEmpty()) return
        // The run's own last character decides whether the text after it may start with a space.
        val isSpaceAfter = isAtSpace
        addNode(Styled(style = style, children = children))
        isAtSpace = isSpaceAfter
    }

    /** Runs [block] and returns the nodes it added, so they can become the children of a link or styled run. */
    fun collect(block: () -> Unit): List<RichNode> {
        lists.add(mutableListOf())
        block()
        return lists.removeAt(lists.lastIndex)
    }

    /** The finished tree. */
    fun finish(): List<RichNode> {
        endParagraph()
        return blockLists.first().toList()
    }

    /** Adds [node]: text merges into a text node before it unless empty, a line break drops the space before it. */
    fun addNode(node: RichNode) {
        if (node !is Text) {
            val isLineBreak = node == LineBreak
            if (isLineBreak) current.trimTrailingSpace()
            current.add(node)
            isAtSpace = isLineBreak
            return
        }
        val text = if (isAtSpace && preformattedDepth == 0) node.text.removePrefix(SPACE) else node.text
        if (text.isEmpty()) return
        val previous = current.lastOrNull()
        if (previous is Text) {
            current[current.lastIndex] = Text(text = previous.text + text)
        } else {
            current.add(Text(text = text))
        }
        isAtSpace = text.endsWith(SPACE)
    }
}

/** The block holding these nodes: a list item [depth] lists deep behind [marker], or a paragraph without one. */
private fun List<RichNode>.toBlock(
    marker: ListMarker?,
    depth: Int,
): RichNode =
    marker?.let { ListItem(depth = depth, marker = it, children = this) }
        ?: Paragraph(children = this)

/** Drops a space that ends the last text of these nodes. */
private fun MutableList<RichNode>.trimTrailingSpace() {
    val last = lastOrNull() as? Text ?: return
    val trimmed = last.text.removeSuffix(SPACE)
    if (trimmed.isEmpty()) {
        removeAt(lastIndex)
    } else {
        this[lastIndex] = Text(text = trimmed)
    }
}

/** This text as text and [Emoji] nodes, for each `:shortcode:` that [emojis] knows. */
private fun String.splitEmojis(emojis: Map<String, String>): List<RichNode> {
    val nodes = mutableListOf<RichNode>()
    var start = 0
    var search = 0
    var match = SHORTCODE.find(this, search)
    while (match != null) {
        val shortcode = match.groupValues[1]
        val url = emojis[shortcode]
        if (url == null) {
            // The closing colon may open the next shortcode.
            search = match.range.last
        } else {
            nodes += Text(text = substring(startIndex = start, endIndex = match.range.first))
            nodes += Emoji(shortcode = shortcode, url = url)
            start = match.range.last + 1
            search = start
        }
        match = SHORTCODE.find(this, search)
    }
    nodes += Text(text = substring(startIndex = start))
    return nodes
}

/** This text with every run of HTML whitespace turned into one space. */
private fun String.collapsed(): String = replace(WHITESPACE, SPACE)
