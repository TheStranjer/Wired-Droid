package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The reader's Connected preferences, as the server sends them. */
@Serializable
internal data class ConnectedPreferencesEntity(
    /** See [ConnectedPreferences.consent]; null until the reader chooses. */
    val consent: String? = null,
    /** Which languages Connected keeps. */
    @SerialName("language_filter") val languageFilter: LanguageFilterEntity = LanguageFilterEntity(),
)
