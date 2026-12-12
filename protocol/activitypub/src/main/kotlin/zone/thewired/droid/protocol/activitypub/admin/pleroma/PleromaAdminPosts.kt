package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.admin.AdminPostsApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.admin.PLEROMA_ADMIN_ROOT
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.mapping.toPost
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED

/** Where the admin API keeps posts. */
private const val STATUSES_PATH = "$PLEROMA_ADMIN_ROOT/statuses"

/** The Pleroma dialect's post moderation, through [api]; [localHost] completes local handles. */
internal class PleromaAdminPosts(
    /** Calls the server. */
    private val api: ApiClient,
    /** The host of the server's own accounts, for handles. */
    private val localHost: String,
) : AdminPostsApi {
    override suspend fun setSensitive(
        postId: String,
        isSensitive: Boolean,
    ): Outcome<Post> = change(postId = postId, field = "sensitive" to JsonPrimitive(isSensitive))

    override suspend fun setVisibility(
        postId: String,
        visibility: Visibility,
    ): Outcome<Post> {
        val name = visibility.pleromaAdminName() ?: return UNSUPPORTED
        return change(postId = postId, field = "visibility" to JsonPrimitive(name))
    }

    override suspend fun delete(postId: String): Outcome<Unit> =
        api.delete<Unit>(path = "$STATUSES_PATH/$postId").map { it.body }

    /** Puts one [field] on the post [postId] and reads the post the server answers. */
    private suspend fun change(
        postId: String,
        field: Pair<String, JsonPrimitive>,
    ): Outcome<Post> =
        api
            .putJson<StatusEntity>(path = "$STATUSES_PATH/$postId", body = JsonObject(mapOf(field)))
            .map { it.body.toPost(localHost) }
}

/** The visibility name the admin API takes, or null for one a moderator cannot set (direct, local only). */
internal fun Visibility.pleromaAdminName(): String? =
    when (this) {
        Visibility.Public -> "public"
        Visibility.Unlisted -> "unlisted"
        Visibility.FollowersOnly -> "private"
        Visibility.Direct, Visibility.LocalOnly -> null
    }
