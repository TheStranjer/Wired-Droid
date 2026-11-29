package zone.thewired.droid.core.richtext

import org.jsoup.Jsoup

/**
 * Turns the HTML of a post, bio or display name into a [RichNode] tree.
 *
 * The HTML is hostile: only the elements and attributes the rules know are
 * read, and no HTML ever leaves this object.
 */
public object RichTextParser {
    /**
     * The tree for [html]. [emojis] maps a custom emoji shortcode, without
     * its colons, to the address of its image.
     */
    public fun parse(
        html: String,
        emojis: Map<String, String>,
    ): List<RichNode> {
        val builder = RichTextBuilder(emojis)
        HtmlWalker(builder).walkChildren(Jsoup.parseBodyFragment(html).body(), depth = 0)
        return builder.finish()
    }
}
