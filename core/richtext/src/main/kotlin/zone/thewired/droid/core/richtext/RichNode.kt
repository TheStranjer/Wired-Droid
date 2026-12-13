package zone.thewired.droid.core.richtext

/** One node of the safe rich-text tree that post HTML is parsed into. */
public sealed interface RichNode {
    /** A block of inline content, such as a post paragraph. */
    public data class Paragraph(
        /** The inline nodes of the paragraph, in order. */
        val children: List<RichNode>,
    ) : RichNode

    /** One item of a list: inline content behind a marker, [depth] lists deep (1 for a top-level list). */
    public data class ListItem(
        /** How many lists the item sits in; 1 for an item of a top-level list. */
        val depth: Int,
        /** The bullet or number before the item. */
        val marker: ListMarker,
        /** The inline nodes of the item, in order. */
        val children: List<RichNode>,
    ) : RichNode

    /** A quoted passage: the blocks it holds, which may be paragraphs, list items or quotes. */
    public data class Quote(
        /** The blocks of the quoted passage, in order. */
        val children: List<RichNode>,
    ) : RichNode

    /** A heading, [level] 1 to 6 as in `h1` to `h6`, of inline content. */
    public data class Heading(
        /** How deep the heading sits: 1 for the top one, 6 for the lowest. */
        val level: Int,
        /** The inline nodes of the heading, in order. */
        val children: List<RichNode>,
    ) : RichNode

    /** A block of preformatted text, every space and line break kept; never markup. */
    public data class CodeBlock(
        /** The text of the block, lines separated by newlines. */
        val text: String,
    ) : RichNode

    /** A run of inline content set in one [InlineStyle]; runs nest, so their styles add up. */
    public data class Styled(
        /** How the run is set. */
        val style: InlineStyle,
        /** The inline nodes of the run, in order. */
        val children: List<RichNode>,
    ) : RichNode

    /** A forced line break inside a paragraph. */
    public data object LineBreak : RichNode

    /** Plain text, with whitespace already collapsed. */
    public data class Text(
        /** The text itself; never HTML. */
        val text: String,
    ) : RichNode

    /** A link to a web page; the [url] is always `http` or `https`. */
    public data class Link(
        /** The link target. */
        val url: String,
        /** What the link shows. */
        val children: List<RichNode>,
    ) : RichNode

    /** A mention of an account. */
    public data class Mention(
        /** The address of the mentioned account's profile. */
        val url: String,
        /** The mention as shown, for example `@lain`. */
        val text: String,
    ) : RichNode

    /** A hashtag. */
    public data class Hashtag(
        /** The tag without its leading `#`. */
        val name: String,
        /** The address of the tag's page. */
        val url: String,
    ) : RichNode

    /** A custom emoji, shown as an image. */
    public data class Emoji(
        /** The shortcode without its colons. */
        val shortcode: String,
        /** The address of the emoji image. */
        val url: String,
    ) : RichNode
}
