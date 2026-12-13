package zone.thewired.droid.core.richtext

import zone.thewired.droid.core.richtext.RichNode.Emoji
import zone.thewired.droid.core.richtext.RichNode.LineBreak
import zone.thewired.droid.core.richtext.RichNode.ListItem
import zone.thewired.droid.core.richtext.RichNode.Paragraph
import zone.thewired.droid.core.richtext.RichNode.Text

/** A single space. */
private const val SPACE = " "

/** What HTML collapses; a no-break space is not part of it. */
private val WHITESPACE = Regex("""[ \t\n\r\f]+""")

/** `:shortcode:`, capturing the shortcode. */
private val SHORTCODE = Regex(":([A-Za-z0-9_+.-]+):")

/**
 * Collects inline nodes into paragraphs and list items, collapsing whitespace
 * the way HTML does and merging adjacent text.
 */
internal class RichTextBuilder(
    private val emojis: Map<String, String>,
) {
    /** The blocks finished so far. */
    private val blocks = mutableListOf<RichNode>()

    /** The open paragraph's nodes, then those of each link being collected inside it. */
    private val lists = mutableListOf(mutableListOf<RichNode>())

    /** The inline list nodes are added to: the open paragraph, or a link's children. */
    private val current: MutableList<RichNode> get() = lists.last()

    /** How many `pre` or `code` elements are open; their text is kept as is. */
    private var preformattedDepth = 0

    /** Whether the next collapsible text would start with a space HTML would not show. */
    private var isAtSpace = true

    /** How many lists deep the list item the open paragraph belongs to sits. */
    private var itemDepth = 0

    /** The marker of the list item the open paragraph belongs to, or null when it is a plain paragraph. */
    private var itemMarker: ListMarker? = null

    /** Whether a link's children are being collected. */
    private val isInLink: Boolean get() = lists.size > 1

    /** Adds [text], splitting out the known emoji and collapsing whitespace. */
    fun addText(text: String) {
        val isPreformatted = preformattedDepth > 0
        val collapsed = if (isPreformatted) text else text.collapsed()
        collapsed.splitEmojis(emojis).forEach(::addNode)
    }

    /** Adds a line break, after dropping the space before it. */
    fun addLineBreak() {
        current.trimTrailingSpace()
        current.add(LineBreak)
        isAtSpace = true
    }

    /** Ends the open paragraph; the next one is a list item [depth] lists deep behind [marker]. Ignored in a link. */
    fun startListItem(
        depth: Int,
        marker: ListMarker,
    ) {
        if (isInLink) return
        endParagraph()
        itemDepth = depth
        itemMarker = marker
    }

    /** Ends the open list item, so what follows is a plain paragraph again; ignored in a link. */
    fun finishListItem() {
        if (isInLink) return
        endParagraph()
        itemMarker = null
    }

    /** Ends the open paragraph, if any, so the next inline content starts a new one. */
    fun endParagraph() {
        if (isInLink) return
        current.trimTrailingSpace()
        if (current.isNotEmpty()) {
            blocks += blockOf(current.toList())
            itemMarker = null
        }
        current.clear()
        isAtSpace = true
    }

    /** Runs [block], keeping the whitespace of the text it adds as is. */
    fun preformatted(block: () -> Unit) {
        preformattedDepth++
        block()
        preformattedDepth--
    }

    /** Runs [block] and returns the nodes it added, so they can become a link's children. */
    fun collect(block: () -> Unit): List<RichNode> {
        lists.add(mutableListOf())
        block()
        return lists.removeAt(lists.lastIndex)
    }

    /** The finished tree. */
    fun finish(): List<RichNode> {
        endParagraph()
        return blocks.toList()
    }

    /** Adds [node], merging text into a text node before it and ignoring empty text. */
    fun addNode(node: RichNode) {
        if (node !is Text) {
            current.add(node)
            isAtSpace = false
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

    /** The block holding [children]: the open list item when there is one, otherwise a paragraph. */
    private fun blockOf(children: List<RichNode>): RichNode =
        itemMarker?.let { ListItem(depth = itemDepth, marker = it, children = children) }
            ?: Paragraph(children = children)
}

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
