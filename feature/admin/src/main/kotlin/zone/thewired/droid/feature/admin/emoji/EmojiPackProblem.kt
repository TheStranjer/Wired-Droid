package zone.thewired.droid.feature.admin.emoji

/** Something the app itself found wrong before asking the server. */
public enum class EmojiPackProblem {
    /** The picked file could not be read. */
    UnreadableFile,

    /** The shortcode is empty or has characters other than letters, digits, `_` and `-`. */
    BadShortcode,
}
