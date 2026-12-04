package zone.thewired.droid.core.database.codec

import kotlinx.serialization.Serializable

/** The cached form of a quote. */
@Serializable
internal data class CachedQuote(
    /** Which quote state: `shown`, `pending`, `removed` or `hidden`. */
    val kind: String,
    /** The quoted post, only when the kind is `shown`. */
    val post: CachedPost? = null,
)
