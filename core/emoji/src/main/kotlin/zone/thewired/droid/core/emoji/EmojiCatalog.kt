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

        /** Where the data files are. Absolute, because a minified build moves this class and not the files. */
        private const val DATA_DIRECTORY = "/zone/thewired/droid/core/emoji/"

        /** The bundled text file [name], in [DATA_DIRECTORY]. */
        private fun readResource(name: String): String {
            val stream = EmojiCatalog::class.java.getResourceAsStream(DATA_DIRECTORY + name)
            val file = checkNotNull(stream) { "missing emoji data $name" }
            return file.use { it.readBytes().decodeToString() }
        }
    }
}
