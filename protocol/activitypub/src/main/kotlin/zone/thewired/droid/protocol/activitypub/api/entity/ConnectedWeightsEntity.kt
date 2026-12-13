package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The reader's Connected ranking weights, as the server sends them. */
@Serializable
internal data class ConnectedWeightsEntity(
    /** See [ConnectedWeights.affinity]. */
    val affinity: Double = 1.0,
    /** See [ConnectedWeights.socialProof]. */
    @SerialName("social_proof") val socialProof: Double = 1.0,
    /** See [ConnectedWeights.velocity]. */
    val velocity: Double = 1.0,
    /** See [ConnectedWeights.tagAffinity]. */
    @SerialName("tag_affinity") val tagAffinity: Double = 1.0,
    /** See [ConnectedWeights.replies]. */
    val replies: Double = 1.0,
    /** See [ConnectedWeights.exploration]. */
    val exploration: Double = 0.2,
    /** See [ConnectedWeights.outOfNetwork]. */
    @SerialName("out_of_network") val outOfNetwork: Double = 0.7,
    /** See [ConnectedWeights.content]. */
    val content: Double = 1.0,
    /** See [ConnectedWeights.visual]. */
    val visual: Double = 1.0,
)
