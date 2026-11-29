package zone.thewired.droid.core.designsystem.component

/** A relative time split into a [unit] and an [amount] of that unit. */
public data class RelativeTimeParts(
    /** The unit to show. */
    val unit: TimeUnitLabel,
    /** How many of [unit]; unused for [TimeUnitLabel.Now] and [TimeUnitLabel.Date]. */
    val amount: Long,
)
