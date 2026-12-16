package zone.thewired.droid.core.emoji

/** Every standard emoji the app offers, in the standard order, loaded once from the bundled data. */
public class EmojiCatalog internal constructor(
    /** Every emoji, in the standard order. */
    public val all: List<UnicodeEmoji>,
) {
    /** The emoji that [query] finds, best first; see [search]. */
    public fun search(query: String): List<UnicodeEmoji> = all.search(query)

    /** Loads the catalog once. */
    public companion object {
        /**
         * The catalog, read from the bundled data on first use; reading it takes a moment, so do it off the main
         * thread.
         */
        public val shared: EmojiCatalog by lazy {
            EmojiCatalog(
                all =
                    parseEmoji(
                        emojiJson = readResource(name = "emoji.json"),
                        shortcodesJson = readResource(name = "shortcodes.json"),
                    ),
            )
        }

        /** The bundled text file [name], next to this class. */
        private fun readResource(name: String): String {
            val file = checkNotNull(EmojiCatalog::class.java.getResourceAsStream(name)) { "missing emoji data $name" }
            return file.use { it.readBytes().decodeToString() }
        }
    }
}
