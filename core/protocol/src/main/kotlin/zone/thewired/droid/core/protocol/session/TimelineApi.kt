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

    /** The posts [ids], in that order, leaving out those the server no longer has. */
    public suspend fun posts(ids: List<String>): Outcome<List<Post>>

    /** The post [postId] with its ancestors and descendants. */
    public suspend fun thread(postId: String): Outcome<PostThread>

    /**
     * The marker of the home timeline, or null when it was never set. Fails as unsupported where the server
     * keeps none.
     */
    public suspend fun homeMarker(): Outcome<Marker?>

    /**
     * Moves the marker of the home timeline to the entry [entryId] and answers with the marker as the server now
     * keeps it, or null when its answer names none. The server does not check that it moves forward; the caller
     * does. Fails as unsupported where the server keeps none.
     */
    public suspend fun saveHomeMarker(entryId: String): Outcome<Marker?>
}
