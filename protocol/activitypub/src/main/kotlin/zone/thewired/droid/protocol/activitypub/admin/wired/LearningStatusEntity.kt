package zone.thewired.droid.protocol.activitypub.admin.wired

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The learned ranking in the Connected report. */
@Serializable
internal data class LearningStatusEntity(
    /** Whether the learned ranking is switched on. */
    @SerialName("enabled") val isEnabled: Boolean = false,
    /** The model in use. */
    @SerialName("active_model") val activeModel: TrainedModelEntity? = null,
    /** The last training. */
    @SerialName("last_training") val lastTraining: TrainedModelEntity? = null,
)
