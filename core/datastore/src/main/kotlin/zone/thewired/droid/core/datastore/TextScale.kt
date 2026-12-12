package zone.thewired.droid.core.datastore

import kotlin.math.roundToInt

/** The range and steps of the app's own text size, kept as a whole percent of the system's. */
public object TextScale {
    /** The smallest text size, in percent. */
    public const val MIN_PERCENT: Int = 75

    /** The largest text size, in percent. */
    public const val MAX_PERCENT: Int = 200

    /** The step between two text sizes, in percent. */
    public const val STEP_PERCENT: Int = 5

    /** The text size of a fresh install: the system's own. */
    public const val DEFAULT_PERCENT: Int = 100

    /** How many percent make a multiplier of one. */
    private const val PERCENT_PER_UNIT: Float = 100f

    /** [percent] rounded to the nearest step and kept between [MIN_PERCENT] and [MAX_PERCENT]. */
    public fun clamp(percent: Int): Int {
        val stepped = (percent + STEP_PERCENT / 2) / STEP_PERCENT * STEP_PERCENT
        return stepped.coerceIn(minimumValue = MIN_PERCENT, maximumValue = MAX_PERCENT)
    }

    /** The allowed percent nearest to the multiplier [scale] (1.0 is 100). */
    public fun percentOf(scale: Float): Int = clamp((scale * PERCENT_PER_UNIT).roundToInt())

    /** The multiplier of [percent]: 100 is 1.0. */
    public fun scaleOf(percent: Int): Float = percent / PERCENT_PER_UNIT

    /** The allowed multiplier nearest to [scale]: [scale] snapped to a step and kept in range. */
    public fun snapScale(scale: Float): Float = scaleOf(percentOf(scale))
}
