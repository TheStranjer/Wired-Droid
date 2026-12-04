package zone.thewired.droid.core.database.codec

import kotlinx.serialization.Serializable

/** The cached form of a handle. */
@Serializable
internal data class CachedHandle(
    /** The user name. */
    val user: String,
    /** The server's host name. */
    val host: String,
)
