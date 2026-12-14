package zone.thewired.droid.protocol.activitypub.admin.wired

import kotlinx.serialization.Serializable

/** The Connected report as `GET /api/v1/wired/admin/connected` sends it. */
@Serializable
internal data class ConnectedStatusEntity(
    /** The instance mode: `off`, `passive` or `crawl`. */
    val mode: String = "passive",
    /** The text model. */
    val text: EmbeddingStatusEntity = EmbeddingStatusEntity(),
    /** The image model. */
    val image: EmbeddingStatusEntity = EmbeddingStatusEntity(),
    /** The learned ranking; absent on servers from before learning. */
    val learning: LearningStatusEntity? = null,
    /** What Connected led to; absent on servers from before learning. */
    val discovery: DiscoveryStatusEntity? = null,
)
