package zone.thewired.droid.core.richtext

import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import zone.thewired.droid.core.richtext.RichNode.Hashtag
import zone.thewired.droid.core.richtext.RichNode.Heading
import zone.thewired.droid.core.richtext.RichNode.LineBreak
import zone.thewired.droid.core.richtext.RichNode.Link
import zone.thewired.droid.core.richtext.RichNode.ListItem
import zone.thewired.droid.core.richtext.RichNode.Mention
import zone.thewired.droid.core.richtext.RichNode.Text

/** The class of a mention link. */
private const val MENTION_CLASS = "mention"

/** The class of a hashtag link. */
private const val HASHTAG_CLASS = "hashtag"

/** The class of the wrapper around a mention link. */
private const val CARD_CLASS = "h-card"

/** The `rel` value of a hashtag link. */
private const val TAG_REL = "tag"

/** Whitespace between the values of an attribute. */
private val SPACES = Regex("""\s+""")

/**
 * Walks a parsed HTML tree and feeds what it keeps to a [RichTextBuilder].
 *
 * Elements the rules do not list are dropped together with their contents,
 * and so is everything nested deeper than [MAX_DEPTH]. With
 * [isQuoteFallbackHidden], so is every element of the quote fallback class,
 * whatever its tag.
 */
internal class HtmlWalker(
    private val builder: RichTextBuilder,
    private val isQuoteFallbackHidden: Boolean,
) {
    /** The lists open around the element being walked, innermost last. */
    private val openLists = mutableListOf<OpenList>()

    /** Walks the children of [parent], which sits [depth] elements below the body. */
    fun walkChildren(
        parent: Element,
        depth: Int,
    ) {
        parent.childNodes().forEach { walkNode(it, depth) }
    }

    /** Handles one node: text is added, elements go by their tag, the rest is dropped. */
    private fun walkNode(
        node: Node,
        depth: Int,
    ) {
        when (node) {
            is TextNode -> builder.addText(node.wholeText)
            is Element -> if (depth < MAX_DEPTH) walkElement(node, depth)
        }
    }

    /** Handles [element] by its tag name. */
    private fun walkElement(
        element: Element,
        depth: Int,
    ) {
        if (isQuoteFallbackHidden && element.hasClass(QUOTE_FALLBACK_CLASS)) return
        val name = element.normalName()
        if (name in STRUCTURE_TAGS) walkStructure(name, element, depth) else walkInline(name, element, depth)
    }

    /** A block-level element: a list, a list item, a quote, a heading, preformatted text or a paragraph. */
    private fun walkStructure(
        name: String,
        element: Element,
        depth: Int,
    ) {
        when (name) {
            in LIST_TAGS -> {
                walkList(element, depth)
            }

            LIST_ITEM_TAG -> {
                walkListItem(element, depth)
            }

            QUOTE_TAG -> {
                builder.quote { walkChildren(element, depth + 1) }
            }

            in HEADING_TAGS -> {
                builder.shapeBlock({ Heading(level = name.drop(n = 1).toInt(), children = it) }) {
                    walkChildren(element, depth + 1)
                }
            }

            PRE_TAG -> {
                builder.codeBlock { walkChildren(element, depth + 1) }
            }

            else -> {
                walkBlock(element, depth)
            }
        }
    }

    /** An element inside a block, or one that is dropped. */
    private fun walkInline(
        name: String,
        element: Element,
        depth: Int,
    ) {
        when {
            name == LINE_BREAK_TAG -> {
                builder.addNode(LineBreak)
            }

            name == ANCHOR_TAG -> {
                walkAnchor(element, depth)
            }

            name == SPAN_TAG -> {
                walkSpan(element, depth)
            }

            name == CODE_TAG -> {
                builder.preformatted { builder.styled(InlineStyle.Code) { walkChildren(element, depth + 1) } }
            }

            else -> {
                STYLE_TAGS[name]?.let { style -> builder.styled(style) { walkChildren(element, depth + 1) } }
            }
        }
    }

    /** A block element: its content is one or more paragraphs of their own. */
    private fun walkBlock(
        element: Element,
        depth: Int,
    ) {
        builder.endParagraph()
        walkChildren(element, depth + 1)
        builder.endParagraph()
    }

    /** A `ul` or `ol`, whose items an `ol` numbers from its `start` attribute (1 when missing or not a number). */
    private fun walkList(
        list: Element,
        depth: Int,
    ) {
        val isOrdered = list.normalName() == ORDERED_LIST_TAG
        openLists += OpenList(isOrdered = isOrdered, next = list.attr(START_ATTRIBUTE).trim().toIntOrNull() ?: 1)
        walkBlock(list, depth)
        openLists.removeAt(openLists.lastIndex)
    }

    /** An `li`: an item of the innermost open list, or a plain paragraph outside any list. */
    private fun walkListItem(
        item: Element,
        depth: Int,
    ) {
        val list = openLists.lastOrNull()
        if (list == null) {
            walkBlock(item, depth)
            return
        }
        val listDepth = openLists.size
        val marker = list.nextMarker()
        builder.shapeBlock({ ListItem(depth = listDepth, marker = marker, children = it) }) {
            walkChildren(item, depth + 1)
        }
    }

    /** A link, mention or hashtag when the `href` is a web address, otherwise just its content. */
    private fun walkAnchor(
        anchor: Element,
        depth: Int,
    ) {
        val href = anchor.attr("href").trim()
        when {
            !WEB_URL.containsMatchIn(href) -> walkChildren(anchor, depth + 1)
            anchor.isHashtag() -> builder.addNode(Hashtag(name = anchor.text().removePrefix("#"), url = href))
            anchor.isMention() -> builder.addNode(Mention(url = href, text = anchor.text()))
            else -> builder.addNode(Link(url = href, children = builder.collect { walkChildren(anchor, depth + 1) }))
        }
    }

    /** A span: hidden URL prefixes are dropped, a shortened URL gets an ellipsis, the rest is its content. */
    private fun walkSpan(
        span: Element,
        depth: Int,
    ) {
        if (span.hasClass(INVISIBLE_CLASS)) return
        walkChildren(span, depth + 1)
        if (span.hasClass(ELLIPSIS_CLASS)) builder.addNode(Text(text = ELLIPSIS))
    }

    private companion object {
        /** How many elements may nest before the rest is dropped, so hostile HTML cannot exhaust the stack. */
        const val MAX_DEPTH = 64

        /** The tag of a line break. */
        const val LINE_BREAK_TAG = "br"

        /** The tag of a link. */
        const val ANCHOR_TAG = "a"

        /** The tag of a span. */
        const val SPAN_TAG = "span"

        /** The class of a span with a hidden URL prefix. */
        const val INVISIBLE_CLASS = "invisible"

        /** The class of a span with a shortened URL. */
        const val ELLIPSIS_CLASS = "ellipsis"

        /** The class of the element a quote post puts its fallback line, the address of the quoted post, in. */
        const val QUOTE_FALLBACK_CLASS = "quote-inline"

        /** What a shortened URL ends with. */
        const val ELLIPSIS = "…"

        /** The tag of an ordered list. */
        const val ORDERED_LIST_TAG = "ol"

        /** The tag of a list item. */
        const val LIST_ITEM_TAG = "li"

        /** The attribute holding the number an ordered list starts at. */
        const val START_ATTRIBUTE = "start"

        /** Elements that become paragraphs of their own. */
        val BLOCK_TAGS = setOf("p")

        /** Elements that become headings, each named `h` and its level. */
        val HEADING_TAGS = setOf("h1", "h2", "h3", "h4", "h5", "h6")

        /** Elements that hold list items. */
        val LIST_TAGS = setOf("ul", "ol")

        /** The tag of a quoted passage. */
        const val QUOTE_TAG = "blockquote"

        /** The tag of inline code, whose text keeps its whitespace. */
        const val CODE_TAG = "code"

        /** The tag of preformatted text, which keeps its whitespace. */
        const val PRE_TAG = "pre"

        /** Elements that shape the blocks of a post. */
        val STRUCTURE_TAGS = BLOCK_TAGS + LIST_TAGS + HEADING_TAGS + LIST_ITEM_TAG + QUOTE_TAG + PRE_TAG

        /** Formatting elements and the style each keeps. */
        private val STYLE_TAGS: Map<String, InlineStyle> =
            mapOf(
                "strong" to InlineStyle.Bold,
                "b" to InlineStyle.Bold,
                "em" to InlineStyle.Italic,
                "i" to InlineStyle.Italic,
                "u" to InlineStyle.Underline,
                "del" to InlineStyle.Strikethrough,
                "s" to InlineStyle.Strikethrough,
            )

        /** A web address, which is the only kind of link that is kept. */
        val WEB_URL = Regex("^https?://", RegexOption.IGNORE_CASE)
    }
}

/** Whether this link points at a hashtag. */
private fun Element.isHashtag(): Boolean = hasClass(HASHTAG_CLASS) || TAG_REL in attr("rel").lowercase().split(SPACES)

/** Whether this link points at an account. */
private fun Element.isMention(): Boolean = hasClass(MENTION_CLASS) || parents().any { it.hasClass(CARD_CLASS) }
