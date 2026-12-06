package zone.thewired.droid.core.richtext

import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import zone.thewired.droid.core.richtext.RichNode.Hashtag
import zone.thewired.droid.core.richtext.RichNode.Link
import zone.thewired.droid.core.richtext.RichNode.Mention
import zone.thewired.droid.core.richtext.RichNode.Text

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
        when {
            name in BLOCK_TAGS -> walkBlock(element, depth)
            name == LINE_BREAK_TAG -> builder.addLineBreak()
            name == ANCHOR_TAG -> walkAnchor(element, depth)
            name == SPAN_TAG -> walkSpan(element, depth)
            name in PREFORMATTED_TAGS -> builder.preformatted { walkChildren(element, depth + 1) }
            name in INLINE_TAGS -> walkChildren(element, depth + 1)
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

    /** A link, mention or hashtag when the `href` is a web address, otherwise just its content. */
    private fun walkAnchor(
        anchor: Element,
        depth: Int,
    ) {
        val href = anchor.attr("href").trim()
        when {
            !WEB_URL.containsMatchIn(href) -> walkChildren(anchor, depth + 1)
            isHashtag(anchor) -> builder.addNode(Hashtag(name = anchor.text().removePrefix("#"), url = href))
            isMention(anchor) -> builder.addNode(Mention(url = href, text = anchor.text()))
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

    /** Whether [anchor] points at a hashtag. */
    private fun isHashtag(anchor: Element): Boolean =
        anchor.hasClass(HASHTAG_CLASS) || TAG_REL in anchor.attr("rel").lowercase().split(SPACES)

    /** Whether [anchor] points at an account. */
    private fun isMention(anchor: Element): Boolean =
        anchor.hasClass(MENTION_CLASS) || anchor.parents().any { it.hasClass(CARD_CLASS) }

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

        /** The class of a mention link. */
        const val MENTION_CLASS = "mention"

        /** The class of a hashtag link. */
        const val HASHTAG_CLASS = "hashtag"

        /** The class of the wrapper around a mention link. */
        const val CARD_CLASS = "h-card"

        /** The `rel` value of a hashtag link. */
        const val TAG_REL = "tag"

        /** What a shortened URL ends with. */
        const val ELLIPSIS = "…"

        /** Elements that become paragraphs of their own. */
        val BLOCK_TAGS = setOf("p", "li", "blockquote", "ul", "ol", "h1", "h2", "h3", "h4", "h5", "h6")

        /** Elements whose text keeps its whitespace. */
        val PREFORMATTED_TAGS = setOf("pre", "code")

        /** Formatting elements, kept for their children only. */
        val INLINE_TAGS = setOf("strong", "b", "em", "i", "u", "del", "s")

        /** A web address, which is the only kind of link that is kept. */
        val WEB_URL = Regex("^https?://", RegexOption.IGNORE_CASE)

        /** Whitespace between the values of an attribute. */
        val SPACES = Regex("""\s+""")
    }
}
