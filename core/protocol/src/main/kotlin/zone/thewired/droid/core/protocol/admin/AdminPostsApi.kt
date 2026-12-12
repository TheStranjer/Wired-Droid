package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.Outcome

/** Moderating single posts, for staff. */
public interface AdminPostsApi {
    /** Marks the post [postId] sensitive, or not ([isSensitive]); answers the post as it now is. */
    public suspend fun setSensitive(
        postId: String,
        isSensitive: Boolean,
    ): Outcome<Post>

    /**
     * Narrows the post [postId] to [visibility] (public, unlisted or followers only); answers the post as it now is.
     */
    public suspend fun setVisibility(
        postId: String,
        visibility: Visibility,
    ): Outcome<Post>

    /** Deletes the post [postId] as a moderator. */
    public suspend fun delete(postId: String): Outcome<Unit>
}
