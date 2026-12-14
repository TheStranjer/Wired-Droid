package zone.thewired.droid.core.protocol.admin

/** One embedding model: whether it is set up and switched on, which it is, and how far it got. */
public data class EmbeddingStatus(
    /** Whether the server has the model's files. */
    val isConfigured: Boolean,
    /** Whether an admin switched the model on. */
    val isEnabled: Boolean,
    /** The model's fingerprint, or null when there is none. */
    val model: String?,
    /** How many posts have a vector. */
    val embedded: Long,
    /** The last embedding run, or null when none ran. */
    val lastRun: EmbeddingRun?,
)
