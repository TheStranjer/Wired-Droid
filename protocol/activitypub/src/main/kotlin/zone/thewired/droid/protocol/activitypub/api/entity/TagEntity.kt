package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** A hashtag used in a status. */
@Serializable
internal data class TagEntity(
    /** The tag without the leading `#`. */
    val name: String,
    /** The URL of the tag's page. */
    val url: String = "",
)
