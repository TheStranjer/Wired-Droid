package zone.thewired.droid.protocol.activitypub.admin.wired

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One trained ranking model in the Connected report. */
@Serializable
internal data class TrainedModelEntity(
    /** When it was trained, in ISO 8601. */
    @SerialName("trained_at") val trainedAt: String,
    /** Impressions it was trained on. */
    val rows: Long = 0,
    /** Its AUC on held-out impressions. */
    @SerialName("auc_model") val aucModel: Double = 0.0,
    /** The hand-tuned ranking's AUC on the same impressions. */
    @SerialName("auc_baseline") val aucBaseline: Double = 0.0,
    /** Whether the training made it the active model; absent for the active model itself. */
    @SerialName("activated") val isActivated: Boolean? = null,
)
