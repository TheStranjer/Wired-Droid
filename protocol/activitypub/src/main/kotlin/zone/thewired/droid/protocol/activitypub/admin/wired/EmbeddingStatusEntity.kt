package zone.thewired.droid.protocol.activitypub.admin.wired

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One embedding model in the Connected report. */
@Serializable
internal data class EmbeddingStatusEntity(
    /** Whether the server has the model's files. */
    @SerialName("configured") val isConfigured: Boolean = false,
    /** Whether the model is switched on. */
    @SerialName("enabled") val isEnabled: Boolean = false,
    /** The model's fingerprint. */
    val model: String? = null,
    /** How many posts have a vector. */
    val embedded: Long = 0,
    /** The last embedding run. */
    @SerialName("last_run") val lastRun: EmbeddingRunEntity? = null,
)
