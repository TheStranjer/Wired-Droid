package zone.thewired.droid.core.model

import kotlin.time.Instant

/**
 * A labelled entry on a profile, such as a website link.
 */
public data class ProfileField(
    /** The label of the field. */
    val name: String,
    /** The value of the field, as HTML exactly as the server sent it; it is hostile. */
    val value: String,
    /** When the server verified the value (for a link, that it links back); null when unverified. */
    val verifiedAt: Instant?,
)
