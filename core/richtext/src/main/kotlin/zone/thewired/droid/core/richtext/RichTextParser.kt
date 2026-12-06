package zone.thewired.droid.core.richtext

import org.jsoup.Jsoup

/**
 * Turns the HTML of a post, bio or display name into a [RichNode] tree.
 *
 * The HTML is hostile: only the elements and attributes the rules know are
 * read, and no HTML ever leaves this object.
 */
public object RichTextParser {
    /** The selector of the links inside a quote's fallback line. */
    private const val QUOTE_FALLBACK_LINKS = ".quote-inline a[href]"

    /**
     * The tree for [html]. [emojis] maps a custom emoji shortcode, without
     * its colons, to the address of its image. With [isQuoteFallbackHidden],
     * every element with the class `quote-inline`, whatever its tag, is
     * dropped with its contents: it is the fallback line of a quote post,
     * which the quoted post replaces.
     */
    public fun parse(
        html: String,
        emojis: Map<String, String>,
        isQuoteFallbackHidden: Boolean = false,
    ): List<RichNode> {
        val builder = RichTextBuilder(emojis)
        HtmlWalker(builder, isQuoteFallbackHidden).walkChildren(Jsoup.parseBodyFragment(html).body(), depth = 0)
        return builder.finish()
    }

    /**
     * The addresses, trimmed, of the links inside the elements of [html]
     * with the class `quote-inline`, the fallback line of a quote post.
     */
    public fun quoteFallbackLinks(html: String): Set<String> =
        Jsoup
            .parseBodyFragment(html)
            .select(QUOTE_FALLBACK_LINKS)
            .map { it.attr("href").trim() }
            .toSet()
}
