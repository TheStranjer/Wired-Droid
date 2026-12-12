package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.admin.AdminPostsApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** An [AdminPostsApi] whose answers a test sets and whose calls it can read back. */
public class FakeAdminPostsApi : AdminPostsApi {
    /** Every call so far, e.g. `delete 50`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [setSensitive]. */
    public var setSensitive: suspend (String, Boolean) -> Outcome<Post> = { _, _ -> UNSUPPORTED }

    /** The answer to [setVisibility]. */
    public var setVisibility: suspend (String, Visibility) -> Outcome<Post> = { _, _ -> UNSUPPORTED }

    /** The answer to [delete]. */
    public var delete: suspend (String) -> Outcome<Unit> = { UNSUPPORTED }

    override suspend fun setSensitive(
        postId: String,
        isSensitive: Boolean,
    ): Outcome<Post> {
        calls += "setSensitive $postId $isSensitive"
        return setSensitive.invoke(postId, isSensitive)
    }

    override suspend fun setVisibility(
        postId: String,
        visibility: Visibility,
    ): Outcome<Post> {
        calls += "setVisibility $postId ${visibility.name}"
        return setVisibility.invoke(postId, visibility)
    }

    override suspend fun delete(postId: String): Outcome<Unit> {
        calls += "delete $postId"
        return delete.invoke(postId)
    }
}
