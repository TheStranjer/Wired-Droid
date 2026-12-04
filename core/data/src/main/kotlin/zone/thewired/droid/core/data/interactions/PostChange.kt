package zone.thewired.droid.core.data.interactions

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.SessionError

/** What came of a change the reader asked for on a post. */
public sealed interface PostChange {
    /** The server took the change; [post] is the post as it answered, with the row's boost kept. */
    public data class Applied(
        /** The post as it is now. */
        val post: Post,
    ) : PostChange

    /** The change failed for [error] and the post is back as it was. */
    public data class Failed(
        /** Why it failed. */
        val error: SessionError,
    ) : PostChange

    /** Nothing was sent, such as a vote on a post without a poll. */
    public data object Skipped : PostChange
}
