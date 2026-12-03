package zone.thewired.droid.core.trackinfo

/** Tidies the titles and channel names video and music sites use into plain titles and artists. */
public object TitleCleaner {
    /** Tags in brackets or parentheses that describe the upload, not the song. */
    private val NOISE =
        Regex(
            """\s*[(\[](?:official\s+)?(?:music\s+|lyric\s+)?""" +
                """(?:video|audio|visuali[sz]er|lyrics?|hd|hq|4k|mv|m/v|explicit)(?:\s+video)?[)\]]""",
            RegexOption.IGNORE_CASE,
        )

    /** A trailing `| …` or `// …` part that names the upload. */
    private val UPLOAD_TAIL = Regex("""\s*(?:\||//|｜).*(?:official|video|audio|lyrics).*$""", RegexOption.IGNORE_CASE)

    /** A ` - Remastered 2011` style suffix, or `(Remastered)`, `(2011 Remaster)`, `(4K Remaster)`. */
    private val REMASTER =
        Regex(
            """\s*(?:-\s*|[(\[])\s*(?:(?:\d{4}|4k|hd)\s+)?remaster(?:ed)?(?:\s+\d{4})?(?:\s+version)?[)\]]?\s*$""",
            RegexOption.IGNORE_CASE,
        )

    /** A run of white space, to be written as one space. */
    private val WHITESPACE = Regex("""\s+""")

    /** The separators between an artist and a title in an upload's title. */
    private val SEPARATORS = listOf(" - ", " – ", " — ", " -- ")

    /** Quotes around a whole title. */
    private val QUOTES = Regex("""^["“”'‘’](.+)["“”'‘’]$""")

    /** Channel name suffixes that are not part of the artist's name. */
    private val CHANNEL_SUFFIX = Regex("""(?:\s+-\s+Topic|VEVO|\s+Official(?:\s+Channel)?)$""")

    /** [raw] without upload tags, a remaster suffix, an upload tail or surrounding quotes, and with single spaces. */
    public fun cleanTitle(raw: String): String {
        val plain =
            listOf(NOISE, UPLOAD_TAIL, REMASTER)
                .fold(raw) { text, unwanted -> unwanted.replace(input = text, replacement = "") }
                .replace(regex = WHITESPACE, replacement = " ")
                .trim()
        val quoted = QUOTES.matchEntire(plain) ?: return plain
        return quoted.groupValues[1].trim()
    }

    /**
     * [raw] split into artist and title at the first separator, both cleaned, or null when there is none or a side
     * is blank.
     */
    public fun splitArtist(raw: String): Pair<String, String>? {
        val (index, separator) = raw.findAnyOf(SEPARATORS) ?: return null
        val artist = cleanTitle(raw.take(index))
        val title = cleanTitle(raw.drop(index + separator.length))
        return if (artist.isEmpty() || title.isEmpty()) null else artist to title
    }

    /** [raw], a channel or account name, without `- Topic`, `VEVO` or `Official` suffixes, trimmed. */
    public fun cleanChannel(raw: String): String = CHANNEL_SUFFIX.replace(input = raw.trim(), replacement = "").trim()
}
