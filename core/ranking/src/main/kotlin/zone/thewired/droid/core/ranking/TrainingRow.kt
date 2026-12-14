package zone.thewired.droid.core.ranking

/**
 * One impression the model learns from. Engaged means liked, replied, boosted or looked at for 5 s or more, as the
 * caller decides.
 */
public data class TrainingRow(
    /** The post's ranking features, in the order of [FeatureSchema.NAMES]. */
    val features: List<Double>,
    /** The server's own score for the post. */
    val serverScore: Double,
    /** Whether the reader engaged with the post. */
    val isEngaged: Boolean,
)
