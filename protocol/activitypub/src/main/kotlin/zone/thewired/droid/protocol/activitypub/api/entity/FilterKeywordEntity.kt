package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One keyword of a v2 filter. */
@Serializable
internal data class FilterKeywordEntity(
    /** The keyword's id. */
    val id: String,
    /** The word or phrase. */
    val keyword: String = "",
    /** Whether it must match a whole word. */
    @SerialName("whole_word") val isWholeWord: Boolean = true,
)
