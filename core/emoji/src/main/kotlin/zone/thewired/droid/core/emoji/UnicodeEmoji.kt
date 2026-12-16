package zone.thewired.droid.core.emoji

/** One standard emoji: what it is, what it is called and searched by, and its skin-tone variants. */
public data class UnicodeEmoji(
    /** The emoji itself, as text. */
    public val emoji: String,
    /** Its name in English, lower case, such as "waving hand". */
    public val name: String,
    /** The group it belongs to. */
    public val group: EmojiGroup,
    /** Words it is also found by. */
    public val keywords: List<String>,
    /** Its shortcodes without colons, such as "thumbsup"; may be empty. */
    public val shortcodes: List<String>,
    /** The same emoji in the five skin tones, lightest first; empty when it has none. */
    public val skinTones: List<String>,
)
