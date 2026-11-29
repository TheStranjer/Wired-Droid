package zone.thewired.droid.core.richtext

import zone.thewired.droid.core.richtext.RichNode.Emoji
import zone.thewired.droid.core.richtext.RichNode.LineBreak
import zone.thewired.droid.core.richtext.RichNode.Paragraph
import zone.thewired.droid.core.richtext.RichNode.Text

/**
 * Collects inline nodes into paragraphs, collapsing whitespace the way HTML
 * does and merging adjacent text.
 */
internal class RichTextBuilder(
    private val emojis: Map<String, String>,
) {
    /** The paragraphs finished so far. */
    private val paragraphs = mutableListOf<RichNode>()

    /** The open paragraph's nodes, then those of each link being collected inside it. */
    private val lists = mutableListOf(mutableListOf<RichNode>())

    /** The inline list nodes are added to: the open paragraph, or a link's children. */
    private val current: MutableList<RichNode> get() = lists.last()

    /** How many `pre` or `code` elements are open; their text is kept as is. */
    private var preformattedDepth = 0

    /** Whether the next collapsible text would start with a space HTML would not show. */
    private var isAtSpace = true

    /** Whether a link's children are being collected. */
    private val isInLink: Boolean get() = lists.size > 1

    /** Adds [text], splitting out the known emoji and collapsing whitespace. */
    fun addText(text: String) {
        val isPreformatted = preformattedDepth > 0
        val collapsed = if (isPreformatted) text else collapse(text)
        splitEmojis(collapsed).forEach(::addNode)
    }

    /** Adds a line break, after dropping the space before it. */
    fun addLineBreak() {
        trimTrailingSpace()
        current.add(LineBreak)
        isAtSpace = true
    }

    /** Ends the open paragraph, if any, so the next inline content starts a new one. */
    fun endParagraph() {
        if (isInLink) return
        trimTrailingSpace()
        if (current.isNotEmpty()) paragraphs += Paragraph(children = current.toList())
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
        return paragraphs.toList()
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

    /** Drops a space that ends the last text of [current]. */
    private fun trimTrailingSpace() {
        val last = current.lastOrNull() as? Text ?: return
        val trimmed = last.text.removeSuffix(SPACE)
        if (trimmed.isEmpty()) {
            current.removeAt(current.lastIndex)
        } else {
            current[current.lastIndex] = Text(text = trimmed)
        }
    }

    /** [text] as text and [Emoji] nodes, for each `:shortcode:` that [emojis] knows. */
    private fun splitEmojis(text: String): List<RichNode> {
        val nodes = mutableListOf<RichNode>()
        var start = 0
        var search = 0
        var match = SHORTCODE.find(text, search)
        while (match != null) {
            val shortcode = match.groupValues[1]
            val url = emojis[shortcode]
            if (url == null) {
                // The closing colon may open the next shortcode.
                search = match.range.last
            } else {
                nodes += Text(text = text.substring(startIndex = start, endIndex = match.range.first))
                nodes += Emoji(shortcode = shortcode, url = url)
                start = match.range.last + 1
                search = start
            }
            match = SHORTCODE.find(text, search)
        }
        nodes += Text(text = text.substring(startIndex = start))
        return nodes
    }

    /** [text] with every run of HTML whitespace turned into one space. */
    private fun collapse(text: String): String = text.replace(WHITESPACE, SPACE)

    private companion object {
        /** A single space. */
        const val SPACE = " "

        /** What HTML collapses; a no-break space is not part of it. */
        val WHITESPACE = Regex("""[ \t\n\r\f]+""")

        /** `:shortcode:`, capturing the shortcode. */
        val SHORTCODE = Regex(":([A-Za-z0-9_+.-]+):")
    }
}
