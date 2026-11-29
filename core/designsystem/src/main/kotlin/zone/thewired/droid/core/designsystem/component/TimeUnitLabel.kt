package zone.thewired.droid.core.designsystem.component

/** The unit a relative time is shown in, the coarsest one that fits. */
public enum class TimeUnitLabel {
    /** Under five seconds ago, or in the future. */
    Now,

    /** Under a minute ago. */
    Seconds,

    /** Under an hour ago. */
    Minutes,

    /** Under a day ago. */
    Hours,

    /** Under a week ago. */
    Days,

    /** A week or more ago: show the calendar date instead. */
    Date,
}
