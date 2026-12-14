package zone.thewired.droid.core.protocol.admin

import kotlin.time.Instant

/** One trained ranking model and how it scored against the hand-tuned ranking. */
public data class TrainedModel(
    /** When it was trained. */
    val trainedAt: Instant,
    /** Impressions it was trained on. */
    val rows: Long,
    /** Its AUC on held-out impressions. */
    val aucModel: Double,
    /** The hand-tuned ranking's AUC on the same impressions. */
    val aucBaseline: Double,
    /** Whether the training made it the active model; null for the active model itself. */
    val isActivated: Boolean?,
)
