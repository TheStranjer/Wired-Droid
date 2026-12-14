package zone.thewired.droid.core.database.learning

import kotlinx.serialization.json.Json

/** [features] as the JSON text a [DeviceImpressionEntity] stores. */
public fun encodeFeatures(features: List<Double>): String = Json.encodeToString(features)

/** The features [text] holds, or null when it is not a JSON array of numbers. */
public fun decodeFeatures(text: String): List<Double>? =
    try {
        Json.decodeFromString<List<Double>>(text)
    } catch (ignored: IllegalArgumentException) {
        // A SerializationException is an IllegalArgumentException, so this covers text that is not JSON too.
        null
    }
