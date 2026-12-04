package zone.thewired.droid.feature.settings.filters

/** How long a filter applies from the moment it is saved. */
public enum class FilterExpiry(
    /** The length in seconds, or null for [Never] and [Kept]. */
    public val seconds: Long?,
) {
    /** The filter never expires. */
    Never(seconds = null),

    /** Half an hour. */
    HalfHour(seconds = 1_800),

    /** One hour. */
    Hour(seconds = 3_600),

    /** Six hours. */
    SixHours(seconds = 21_600),

    /** One day. */
    Day(seconds = 86_400),

    /** One week. */
    Week(seconds = 604_800),

    /** An existing filter keeps the expiry it has. */
    Kept(seconds = null),
}
