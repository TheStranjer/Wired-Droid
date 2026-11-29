package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * The JSON a server sends in a push message.
 *
 * The payload also carries an access token, which is left out on purpose so it is never kept.
 */
@Serializable
internal data class PushPayloadEntity(
    /** The notification's id; servers send it as a number or as a string. */
    @SerialName("notification_id") val notificationId: JsonElement? = null,
    /** The kind of notification, such as `mention`. */
    @SerialName("notification_type") val notificationType: String? = null,
    /** The headline. */
    val title: String? = null,
    /** The text under the headline. */
    val body: String? = null,
)
