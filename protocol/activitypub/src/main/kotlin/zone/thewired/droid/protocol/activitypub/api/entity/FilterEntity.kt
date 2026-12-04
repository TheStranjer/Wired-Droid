package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A content filter as the Mastodon v2 filter API describes it; only the keys this client reads. */
@Serializable
internal data class FilterEntity(
    /** The filter's id. */
    val id: String,
    /** The filter's title. */
    val title: String = "",
    /** The contexts it applies in: `home`, `notifications`, `public`, `thread`, `account`. */
    val context: List<String> = emptyList(),
    /** What a match does: `warn`, `hide` or `blur`. */
    @SerialName("filter_action") val filterAction: String = "warn",
    /** What the filter looks for; only the filter list sends them. */
    val keywords: List<FilterKeywordEntity> = emptyList(),
    /** When the filter stops applying (ISO 8601), or null when it never does. */
    @SerialName("expires_at") val expiresAt: String? = null,
)
