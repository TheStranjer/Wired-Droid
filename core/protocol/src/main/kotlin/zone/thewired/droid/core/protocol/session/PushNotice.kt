package zone.thewired.droid.core.protocol.session

/**
 * A push message that is already decrypted and ready to show.
 */
public data class PushNotice(
    /** The id of the notification the message is about, or null when the server sent none. */
    val notificationId: String?,
    /** The kind of notification, as the server names it, or null when unsaid. */
    val type: String?,
    /** The headline to show. */
    val title: String,
    /** The text under the headline. */
    val body: String,
)
