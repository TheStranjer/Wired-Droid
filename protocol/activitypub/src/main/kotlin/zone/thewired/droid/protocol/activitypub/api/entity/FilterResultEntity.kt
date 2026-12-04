package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** One entry of a status's `filtered` array: a filter that matched it. */
@Serializable
internal data class FilterResultEntity(
    /** The filter that matched; null when the server left it out. */
    val filter: FilterEntity? = null,
)
