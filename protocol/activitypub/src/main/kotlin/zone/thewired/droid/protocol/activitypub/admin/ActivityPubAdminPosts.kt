package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.admin.AdminPostsApi
import zone.thewired.droid.core.protocol.session.Outcome

/** The session's post moderation: every call goes to the admin API of the server's family through [families]. */
internal class ActivityPubAdminPosts(
    /** Finds the family and forwards the calls. */
    private val families: AdminFamilies,
) : AdminPostsApi {
    override suspend fun setSensitive(
        postId: String,
        isSensitive: Boolean,
    ): Outcome<Post> = families.call { it.posts.setSensitive(postId = postId, isSensitive = isSensitive) }

    override suspend fun setVisibility(
        postId: String,
        visibility: Visibility,
    ): Outcome<Post> = families.call { it.posts.setVisibility(postId = postId, visibility = visibility) }

    override suspend fun delete(postId: String): Outcome<Unit> = families.call { it.posts.delete(postId) }
}
