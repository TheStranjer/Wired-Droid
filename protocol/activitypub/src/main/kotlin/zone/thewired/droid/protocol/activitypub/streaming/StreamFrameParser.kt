package zone.thewired.droid.protocol.activitypub.streaming

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.ChatEntity
import zone.thewired.droid.protocol.activitypub.api.entity.ConversationEntity
import zone.thewired.droid.protocol.activitypub.api.entity.NotificationEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.mapping.toChat
import zone.thewired.droid.protocol.activitypub.mapping.toConversation
import zone.thewired.droid.protocol.activitypub.mapping.toNotification
import zone.thewired.droid.protocol.activitypub.mapping.toPost

/**
 * Turns one text frame of the streaming connection into a [StreamEvent].
 *
 * A frame is a JSON object whose `payload` is itself JSON text, so it is decoded twice.
 */
internal object StreamFrameParser {
    /** The event [frame] stands for, mapped on behalf of [localHost]; null for an unknown or unreadable frame. */
    fun parse(
        frame: String,
        localHost: String,
    ): StreamEvent? =
        try {
            decode(frame, localHost)
        } catch (ignored: IllegalArgumentException) {
            // A SerializationException is an IllegalArgumentException: bad JSON, or a payload the mappings refuse.
            null
        }

    /** Reads the frame; a frame that is not a JSON object with a text `event` and `payload` yields null. */
    private fun decode(
        frame: String,
        localHost: String,
    ): StreamEvent? {
        val fields = ApiJson.parseToJsonElement(frame) as? JsonObject ?: return null
        val event = fields.text("event") ?: return null
        val payload = fields.text("payload") ?: return null
        return eventOf(event = event, payload = payload, localHost = localHost)
    }

    /**
     * The event named [event] carrying [payload], or null for a name this client does not read.
     * `update` carries a new status and `status.update` the edited status.
     */
    private fun eventOf(
        event: String,
        payload: String,
        localHost: String,
    ): StreamEvent? =
        when (event) {
            "update" -> {
                val post = ApiJson.decodeFromString<StatusEntity>(payload).toPost(localHost)
                StreamEvent.NewPost(timeline = TimelineKind.Home, post = post)
            }

            "status.update" -> {
                StreamEvent.PostEdited(post = ApiJson.decodeFromString<StatusEntity>(payload).toPost(localHost))
            }

            "delete" -> {
                StreamEvent.PostDeleted(postId = payload)
            }

            "notification" -> {
                val notification = ApiJson.decodeFromString<NotificationEntity>(payload).toNotification(localHost)
                StreamEvent.NewNotification(notification = notification)
            }

            "conversation" -> {
                val conversation = ApiJson.decodeFromString<ConversationEntity>(payload).toConversation(localHost)
                StreamEvent.ConversationUpdated(conversation = conversation)
            }

            "pleroma:chat_update" -> {
                StreamEvent.ChatUpdated(chat = ApiJson.decodeFromString<ChatEntity>(payload).toChat(localHost))
            }

            else -> {
                null
            }
        }
}

/** The text of the member [name]; null when it is missing, JSON null, an object or an array. */
private fun JsonObject.text(name: String): String? = (get(name) as? JsonPrimitive)?.contentOrNull
