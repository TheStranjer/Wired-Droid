package zone.thewired.droid.feature.admin.announcements

/** What the editor found wrong before asking the server. */
public enum class AnnouncementProblem {
    /** The text is blank. */
    EmptyText,

    /** A time could not be read. */
    UnreadableTime,

    /** The end is not after the start. */
    EndsBeforeStart,
}
