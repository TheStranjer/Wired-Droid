package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Post

/**
 * Reading lists of posts and the conversations around them.
 */
public interface TimelineApi {
    /** One page of the timeline [kind], starting at [cursor] or at the newest post when null. */
    public suspend fun timeline(
        kind: TimelineKind,
        cursor: Cursor?,
    ): Outcome<Page<Post>>

    /** The post [postId] on its own, without the conversation around it. */
    public suspend fun post(postId: String): Outcome<Post>

    /** The post [postId] with its ancestors and descendants. */
    public suspend fun thread(postId: String): Outcome<PostThread>
}
