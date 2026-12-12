package zone.thewired.droid.protocol.activitypub.admin.mastodon

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.admin.AdminPostsApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/** The refusal of every post moderation call on Mastodon, which moderates posts only through reports. */
private val NO_POST_ADMIN = Outcome.Failure(SessionError.Unsupported(capability = Capability.AdminPosts))

/** Mastodon's post moderation: none; every call is unsupported. */
internal object MastodonAdminPosts : AdminPostsApi {
    override suspend fun setSensitive(
        postId: String,
        isSensitive: Boolean,
    ): Outcome<Post> = NO_POST_ADMIN

    override suspend fun setVisibility(
        postId: String,
        visibility: Visibility,
    ): Outcome<Post> = NO_POST_ADMIN

    override suspend fun delete(postId: String): Outcome<Unit> = NO_POST_ADMIN
}
