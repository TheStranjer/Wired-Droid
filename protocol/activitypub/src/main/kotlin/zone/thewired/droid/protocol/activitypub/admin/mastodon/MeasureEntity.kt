package zone.thewired.droid.protocol.activitypub.admin.mastodon

import kotlinx.serialization.Serializable

/** One Mastodon dashboard measure. */
@Serializable
internal data class MeasureEntity(
    /** Its key. */
    val key: String,
    /** Its total over the period, as a decimal string. */
    val total: String = "0",
)
