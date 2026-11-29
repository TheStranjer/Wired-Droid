package zone.thewired.droid.core.logging

/** How severe a log message is, from the least to the most. */
public enum class LogLevel {
    /** Detail that only matters while chasing a problem. */
    Debug,

    /** A normal event worth keeping. */
    Info,

    /** Something unexpected that the app recovered from. */
    Warn,

    /** A failure the user may notice. */
    Error,
}
