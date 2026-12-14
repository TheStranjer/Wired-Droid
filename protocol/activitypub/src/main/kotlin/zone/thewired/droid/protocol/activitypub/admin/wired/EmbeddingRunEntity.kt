package zone.thewired.droid.protocol.activitypub.admin.wired

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One embedding run in the Connected report. */
@Serializable
internal data class EmbeddingRunEntity(
    /** When the run happened, in ISO 8601. */
    @SerialName("ran_at") val ranAt: String,
    /** Posts embedded in the run. */
    val embedded: Long = 0,
    /** How long the run took, in milliseconds. */
    val millis: Long = 0,
    /** The most memory the server process used, in kilobytes. */
    @SerialName("peak_rss_kb") val peakRssKb: Long? = null,
    /** Why the run failed. */
    val error: String? = null,
)
