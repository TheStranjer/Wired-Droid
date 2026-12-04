package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.model.ConversationSummary
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.Post

/**
 * A live update the server pushed over the streaming connection.
 */
public sealed interface StreamEvent {
    /** A new post arrived on a timeline. */
    public data class NewPost(
        /** The timeline it belongs to. */
        val timeline: TimelineKind,
        /** The post. */
        val post: Post,
    ) : StreamEvent

    /** A post was edited; [post] is its new version. */
    public data class PostEdited(
        /** The post as it is now. */
        val post: Post,
    ) : StreamEvent

    /** A post was deleted. */
    public data class PostDeleted(
        /** The id of the deleted post. */
        val postId: String,
    ) : StreamEvent

    /** A new notification arrived. */
    public data class NewNotification(
        /** The notification. */
        val notification: Notification,
    ) : StreamEvent

    /** A direct-visibility conversation changed. */
    public data class ConversationUpdated(
        /** The conversation as it is now. */
        val conversation: ConversationSummary,
    ) : StreamEvent

    /** A chat changed. */
    public data class ChatUpdated(
        /** The chat as it is now. */
        val chat: Chat,
    ) : StreamEvent

    /** The connection dropped and is open again; updates sent while it was down were missed. */
    public data object Reconnected : StreamEvent
}
