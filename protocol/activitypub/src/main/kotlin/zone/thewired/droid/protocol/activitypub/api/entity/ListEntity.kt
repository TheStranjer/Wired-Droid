package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** One list as the lists API renders it; the extra fields some servers send are ignored. */
@Serializable
internal data class ListEntity(
    /** The list's id. */
    val id: String,
    /** The list's title. */
    val title: String = "",
)
