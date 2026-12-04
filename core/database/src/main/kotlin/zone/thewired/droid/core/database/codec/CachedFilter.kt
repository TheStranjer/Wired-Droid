package zone.thewired.droid.core.database.codec

import kotlinx.serialization.Serializable

/** The cached form of a matching content filter. */
@Serializable
internal data class CachedFilter(
    /** The server's id for the filter. */
    val id: String,
    /** The filter's title. */
    val title: String,
    /** The filter action's enum name. */
    val action: String,
    /** The enum names of the contexts it applies in. */
    val contexts: List<String>,
)
