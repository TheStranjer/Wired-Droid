package zone.thewired.droid.core.ui.richtext

/** A link the reader tapped in rich text. */
public sealed interface RichLink {
    /** A link to a web page. */
    public data class Url(
        /** The address to open. */
        val url: String,
    ) : RichLink

    /** A mention of an account. */
    public data class Mention(
        /** The address of the mentioned account's profile. */
        val url: String,
        /** The mention as shown, for example `@lain`. */
        val text: String,
    ) : RichLink

    /** A hashtag. */
    public data class Hashtag(
        /** The tag without its leading `#`. */
        val name: String,
        /** The address of the tag's page. */
        val url: String,
    ) : RichLink
}
