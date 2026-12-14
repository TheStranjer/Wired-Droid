package zone.thewired.droid.core.protocol.admin

import kotlin.time.Instant

/** One embedding run. */
public data class EmbeddingRun(
    /** When the run happened. */
    val ranAt: Instant,
    /** Posts embedded in the run. */
    val embedded: Long,
    /** How long the run took, in milliseconds. */
    val millis: Long,
    /** The most memory the server process used during the run, in kilobytes, or null when not measured. */
    val peakMemoryKb: Long?,
    /** Why the run failed, or null when it did not. */
    val error: String?,
)
