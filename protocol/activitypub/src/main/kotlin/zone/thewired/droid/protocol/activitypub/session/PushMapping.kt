package zone.thewired.droid.protocol.activitypub.session

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import zone.thewired.droid.core.protocol.session.PushNotice
import zone.thewired.droid.core.protocol.session.PushSubscription
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.PushPayloadEntity

/** The kinds of notification the app asks the server to push. */
private val ALERTS: List<String> =
    listOf(
        "mention",
        "status",
        "reblog",
        "follow",
        "follow_request",
        "favourite",
        "poll",
        "update",
        "pleroma:emoji_reaction",
        "pleroma:chat_mention",
    )

/** The request body that registers [subscription] for every kind of notification. */
internal fun pushSubscriptionBody(subscription: PushSubscription): JsonObject =
    buildJsonObject {
        putJsonObject(key = "subscription") {
            put(key = "endpoint", value = subscription.endpoint)
            putJsonObject(key = "keys") {
                put(key = "p256dh", value = subscription.publicKey)
                put(key = "auth", value = subscription.authSecret)
            }
        }
        putJsonObject(key = "data") {
            putJsonObject(key = "alerts") { ALERTS.forEach { put(key = it, value = true) } }
            put(key = "policy", value = "all")
        }
    }

/** The payload in [payload], or null when it is not JSON of the expected shape. */
private fun parsePushPayload(payload: String): PushPayloadEntity? =
    try {
        ApiJson.decodeFromString(deserializer = PushPayloadEntity.serializer(), string = payload)
    } catch (ignored: SerializationException) {
        null
    }

/** The notice in [payload]; null when it is not JSON or has neither a title nor a body. */
internal fun decodePushPayload(payload: String): PushNotice? {
    val entity = parsePushPayload(payload) ?: return null
    if (entity.title == null && entity.body == null) return null
    return PushNotice(
        notificationId = (entity.notificationId as? JsonPrimitive)?.contentOrNull,
        type = entity.notificationType,
        title = entity.title.orEmpty(),
        body = entity.body.orEmpty(),
    )
}
