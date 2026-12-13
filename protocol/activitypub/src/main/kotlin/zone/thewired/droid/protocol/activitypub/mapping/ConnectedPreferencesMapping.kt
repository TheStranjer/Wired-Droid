package zone.thewired.droid.protocol.activitypub.mapping

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.ConnectedPreferencesChange
import zone.thewired.droid.protocol.activitypub.api.entity.ConnectedPreferencesEntity

/** The consent each wire word stands for. */
private val CONSENTS: Map<String, ConnectedConsent> =
    mapOf(
        "off" to ConnectedConsent.Off,
        "connected" to ConnectedConsent.Connected,
        "learning" to ConnectedConsent.Learning,
        "device" to ConnectedConsent.Device,
    )

/** These preferences as the app models them; a consent word the app does not know counts as not chosen. */
internal fun ConnectedPreferencesEntity.toConnectedPreferences(): ConnectedPreferences =
    ConnectedPreferences(
        consent = consent?.let { CONSENTS[it] },
        isLanguageFilterOn = languageFilter.isEnabled,
        languages = languageFilter.languages,
    )

/** The wire word of this consent. */
internal fun ConnectedConsent.wireName(): String = name.lowercase()

/** The PUT body of this change: only the preferences it sets. */
internal fun ConnectedPreferencesChange.toJson(): JsonObject =
    buildJsonObject {
        consent?.let { put(key = "consent", value = it.wireName()) }
        if (isLanguageFilterOn != null || languages != null) {
            put(key = "language_filter", element = languageFilterJson())
        }
    }

/** The `language_filter` block of this change's PUT body. */
private fun ConnectedPreferencesChange.languageFilterJson(): JsonObject =
    buildJsonObject {
        isLanguageFilterOn?.let { put(key = "enabled", value = it) }
        languages?.let { codes -> put(key = "languages", element = JsonArray(codes.map(::JsonPrimitive))) }
    }
