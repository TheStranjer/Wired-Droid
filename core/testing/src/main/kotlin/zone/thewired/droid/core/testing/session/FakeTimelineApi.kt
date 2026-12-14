package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Marker
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.TimelineApi
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** A [TimelineApi] whose answers a test sets and whose calls it can read back. */
public class FakeTimelineApi : TimelineApi {
    /** Every call so far, e.g. `timeline Home null`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [timeline]. */
    public var timeline: suspend (TimelineKind, Cursor?) -> Outcome<Page<Post>> = { _, _ -> UNSUPPORTED }

    /** The answer to [post]. */
    public var post: suspend (String) -> Outcome<Post> = { UNSUPPORTED }

    /** The answer to [posts]. */
    public var posts: suspend (List<String>) -> Outcome<List<Post>> = { UNSUPPORTED }

    /** The answer to [thread]. */
    public var thread: suspend (String) -> Outcome<PostThread> = { UNSUPPORTED }

    /** The answer to [homeMarker]. */
    public var homeMarker: suspend () -> Outcome<Marker?> = { UNSUPPORTED }

    /** The answer to [saveHomeMarker]. */
    public var saveHomeMarker: suspend (String) -> Outcome<Marker?> = { UNSUPPORTED }

    override suspend fun homeMarker(): Outcome<Marker?> {
        calls += "homeMarker"
        return homeMarker.invoke()
    }

    override suspend fun saveHomeMarker(entryId: String): Outcome<Marker?> {
        calls += "saveHomeMarker $entryId"
        return saveHomeMarker.invoke(entryId)
    }

    override suspend fun timeline(
        kind: TimelineKind,
        cursor: Cursor?,
    ): Outcome<Page<Post>> {
        calls += "timeline $kind ${FakeDefaults.label(cursor)}"
        return timeline.invoke(kind, cursor)
    }

    override suspend fun post(postId: String): Outcome<Post> {
        calls += "post $postId"
        return post.invoke(postId)
    }

    override suspend fun posts(ids: List<String>): Outcome<List<Post>> {
        calls += "posts ${ids.joinToString(",")}"
        return posts.invoke(ids)
    }

    override suspend fun thread(postId: String): Outcome<PostThread> {
        calls += "thread $postId"
        return thread.invoke(postId)
    }
}
