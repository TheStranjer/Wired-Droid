package zone.thewired.droid.core.protocol.admin

/** Where a report stands. */
public enum class AdminReportState {
    /** Waiting for a moderator. */
    Open,

    /** A moderator acted on it. */
    Resolved,

    /** A moderator closed it without acting. */
    Closed,
}
