package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The language filter of the reader's Connected preferences, as the server sends it. */
@Serializable
internal data class LanguageFilterEntity(
    /** See [ConnectedPreferences.isLanguageFilterOn]. */
    @SerialName("enabled") val isEnabled: Boolean = true,
    /** See [ConnectedPreferences.languages]. */
    val languages: List<String> = emptyList(),
)
