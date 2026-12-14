package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One candidate for ranking on the phone, as the server sends it. */
@Serializable
internal data class CandidateEntity(
    /** The id of the candidate's status. */
    val id: String,
    /** The ranking features, in the order of the batch's feature names. */
    val features: List<Double> = emptyList(),
    /** The server's own score. */
    @SerialName("server_score") val serverScore: Double = 0.0,
    /** Whether the server picked it to show the reader something new. */
    @SerialName("exploration") val isExploration: Boolean = false,
    /** Why the server picked it, in its order. */
    val reasons: List<ConnectedReasonEntity> = emptyList(),
)
