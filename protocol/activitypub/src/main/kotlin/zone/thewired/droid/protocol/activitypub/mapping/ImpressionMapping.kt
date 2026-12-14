package zone.thewired.droid.protocol.activitypub.mapping

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import zone.thewired.droid.core.protocol.session.Impression

/** The longest dwell the server takes for one impression: an hour. */
private const val MAX_DWELL_MILLIS = 3_600_000L

/** The POST body reporting these impressions. */
internal fun List<Impression>.toImpressionsJson(): JsonObject =
    buildJsonObject {
        put(key = "impressions", element = JsonArray(map { it.toJson() }))
    }

/** This impression as one item of the report, its dwell held to what the server takes. */
private fun Impression.toJson(): JsonObject =
    buildJsonObject {
        put(key = "status_id", value = postId)
        put(key = "dwell_ms", value = dwellMillis.coerceIn(minimumValue = 0L, maximumValue = MAX_DWELL_MILLIS))
        put(key = "opened_thread", value = isThreadOpened)
        put(key = "opened_media", value = isMediaOpened)
        put(key = "opened_profile", value = isProfileOpened)
        put(key = "opened_link", value = isLinkOpened)
    }
