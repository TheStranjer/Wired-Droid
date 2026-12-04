package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.encodeURLPathPart
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.InteractionApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.ReactionAccounts
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.Response
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.mapping.toPost

/** The path of one status, which the action names are appended to. */
private const val STATUS_PATH = "/api/v1/statuses/"

/** The path of one status's emoji reactions, for servers that have them. */
private const val REACTIONS_PATH = "/api/v1/pleroma/statuses/"

/** Favouriting, boosting, bookmarking, pinning, reacting and reading who did, through the Mastodon client API. */
internal class ActivityPubInteractions(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
    /** What the account's server can do; reactions need [Capability.EmojiReactions]. */
    val capabilities: Capabilities,
) : InteractionApi {
    /** Reads who favourited, boosted, quoted and reacted. */
    private val engagement = ActivityPubEngagement(api = api, account = account, capabilities = capabilities)

    override suspend fun favouritedBy(
        postId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> = engagement.favouritedBy(postId = postId, cursor = cursor)

    override suspend fun boostedBy(
        postId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> = engagement.boostedBy(postId = postId, cursor = cursor)

    override suspend fun quotedBy(
        postId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> = engagement.quotedBy(postId = postId, cursor = cursor)

    override suspend fun reactionAccounts(postId: String): Outcome<List<ReactionAccounts>> =
        engagement.reactionAccounts(postId)

    override suspend fun setFavourite(
        postId: String,
        favourite: Boolean,
    ): Outcome<Post> = action(postId = postId, name = if (favourite) "favourite" else "unfavourite")

    override suspend fun setBoost(
        postId: String,
        boost: Boolean,
    ): Outcome<Post> =
        action(postId = postId, name = if (boost) "reblog" else "unreblog")
            .map { it.copy(boost = null) }

    override suspend fun setBookmark(
        postId: String,
        bookmark: Boolean,
    ): Outcome<Post> = action(postId = postId, name = if (bookmark) "bookmark" else "unbookmark")

    override suspend fun setPinned(
        postId: String,
        pin: Boolean,
    ): Outcome<Post> = action(postId = postId, name = if (pin) "pin" else "unpin")

    override suspend fun setReaction(
        postId: String,
        emoji: String,
        react: Boolean,
    ): Outcome<Post> {
        if (!capabilities.has(Capability.EmojiReactions)) {
            return Outcome.Failure(SessionError.Unsupported(capability = Capability.EmojiReactions))
        }
        val path = "$REACTIONS_PATH$postId/reactions/${emoji.trim(':').encodeURLPathPart()}"
        val outcome =
            if (react) {
                api.put<StatusEntity>(path)
            } else {
                api.delete<StatusEntity>(path)
            }
        return outcome.toPostOutcome()
    }

    /** Posts the action [name] on the status [postId] and maps the status the server answers. */
    private suspend fun action(
        postId: String,
        name: String,
    ): Outcome<Post> = api.post<StatusEntity>("$STATUS_PATH$postId/$name").toPostOutcome()

    /** This outcome with the answered status mapped to a post on the account's server. */
    private fun Outcome<Response<StatusEntity>>.toPostOutcome(): Outcome<Post> =
        map { it.body.toPost(localHost = account.server.host) }
}
