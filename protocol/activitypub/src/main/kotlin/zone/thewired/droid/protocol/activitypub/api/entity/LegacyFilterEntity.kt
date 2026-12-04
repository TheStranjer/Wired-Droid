package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One filter of the v1 filter API: a single phrase. */
@Serializable
internal data class LegacyFilterEntity(
    /** The filter's id. */
    val id: String,
    /** The word or phrase it looks for. */
    val phrase: String = "",
    /** Where it applies (`home`, `notifications`, `public`, `thread`). */
    val context: List<String> = emptyList(),
    /** When it stops applying (ISO 8601), or null when it never does. */
    @SerialName("expires_at") val expiresAt: String? = null,
    /** Whether the server drops matching posts instead of leaving them to the client. */
    @SerialName("irreversible") val isIrreversible: Boolean = false,
    /** Whether the phrase must match a whole word. */
    @SerialName("whole_word") val isWholeWord: Boolean = true,
)
