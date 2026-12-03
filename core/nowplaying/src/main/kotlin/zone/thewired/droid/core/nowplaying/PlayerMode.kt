package zone.thewired.droid.core.nowplaying

/** What auto-scrobble does with an app's listens. */
public enum class PlayerMode {
    /** Post them without asking, unless the artist had to be guessed. */
    Always,

    /** Ask the reader to check each one before it is posted. */
    Ask,

    /** Leave them alone. */
    Never,
}
