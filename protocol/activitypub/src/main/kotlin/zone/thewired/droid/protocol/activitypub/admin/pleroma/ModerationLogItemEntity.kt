package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** One log entry as the admin API answers it. */
@Serializable
internal data class ModerationLogItemEntity(
    /** Its id: a number on Pleroma, a string on Wired. */
    val id: JsonPrimitive,
    /** What happened, by action. */
    val data: JsonObject = JsonObject(emptyMap()),
    /** When, in Unix seconds. */
    val time: Long = 0,
    /** The server's sentence. */
    val message: String = "",
)
