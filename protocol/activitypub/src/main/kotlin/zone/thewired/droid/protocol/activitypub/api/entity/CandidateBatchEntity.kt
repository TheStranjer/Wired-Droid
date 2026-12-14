package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The candidates for ranking on the phone, as the server sends them. */
@Serializable
internal data class CandidateBatchEntity(
    /** The version of the feature schema. */
    val schema: Int = 0,
    /** The names of the features, in order. */
    @SerialName("feature_names") val featureNames: List<String> = emptyList(),
    /** The candidates, best first by the server's ranking. */
    val candidates: List<CandidateEntity> = emptyList(),
)
