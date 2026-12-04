package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.encodeURLPathPart
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.ReactionAccounts
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.api.entity.EmojiReactionEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.api.pageQuery
import zone.thewired.droid.protocol.activitypub.mapping.toAuthor
import zone.thewired.droid.protocol.activitypub.mapping.toReaction

/** The path of one status in the Mastodon API, which the list names are appended to. */
private const val MASTODON_STATUS_PATH = "/api/v1/statuses/"

/** The path of one status in the Pleroma extensions, which the list names are appended to. */
private const val PLEROMA_STATUS_PATH = "/api/v1/pleroma/statuses/"

/** Reading who favourited, boosted, quoted and reacted to a post. */
internal class ActivityPubEngagement(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
    /** What the account's server can do; quotes and reactions each need their capability. */
    val capabilities: Capabilities,
) {
    /** One page of the accounts that favourited the post [postId], from [cursor]. */
    suspend fun favouritedBy(
        postId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> = accounts(postId = postId, list = "favourited_by", cursor = cursor)

    /** One page of the accounts that boosted the post [postId], from [cursor]. */
    suspend fun boostedBy(
        postId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> = accounts(postId = postId, list = "reblogged_by", cursor = cursor)

    /**
     * One page of the authors of the posts quoting the post [postId], from [cursor], each author once.
     *
     * The standard path is read first; servers that list quotes only under their extension path answer it 404,
     * and the extension path is read instead.
     */
    suspend fun quotedBy(
        postId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> {
        if (!capabilities.has(Capability.QuotePosting)) {
            return Outcome.Failure(SessionError.Unsupported(capability = Capability.QuotePosting))
        }
        val standard = quotes(base = MASTODON_STATUS_PATH, postId = postId, cursor = cursor)
        val isMissing = standard is Outcome.Failure && standard.error == SessionError.NotFound
        return if (isMissing) quotes(base = PLEROMA_STATUS_PATH, postId = postId, cursor = cursor) else standard
    }

    /** One page of the authors quoting the post [postId] from the status path [base], each author once. */
    private suspend fun quotes(
        base: String,
        postId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> {
        val path = "$base${postId.encodeURLPathPart()}/quotes"
        val localHost = account.server.host
        return api.get<List<StatusEntity>>(path = path, query = pageQuery(cursor)).map { response ->
            Page(
                items = response.body.map { it.account.toAuthor(localHost) }.distinctBy { it.id },
                next = response.next,
                previous = response.previous,
            )
        }
    }

    /** Every emoji reaction on the post [postId] with the accounts behind it. */
    suspend fun reactionAccounts(postId: String): Outcome<List<ReactionAccounts>> {
        if (!capabilities.has(Capability.EmojiReactions)) {
            return Outcome.Failure(SessionError.Unsupported(capability = Capability.EmojiReactions))
        }
        val path = "$PLEROMA_STATUS_PATH${postId.encodeURLPathPart()}/reactions"
        val localHost = account.server.host
        return api.get<List<EmojiReactionEntity>>(path).map { response ->
            response.body.map { entity ->
                ReactionAccounts(
                    reaction = entity.toReaction(),
                    accounts = entity.accounts.map { it.toAuthor(localHost) },
                )
            }
        }
    }

    /** One page of the account list named [list] of the post [postId], from [cursor]. */
    private suspend fun accounts(
        postId: String,
        list: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> {
        val path = "$MASTODON_STATUS_PATH${postId.encodeURLPathPart()}/$list"
        val localHost = account.server.host
        return api.get<List<AccountEntity>>(path = path, query = pageQuery(cursor)).map { response ->
            Page(
                items = response.body.map { it.toAuthor(localHost) },
                next = response.next,
                previous = response.previous,
            )
        }
    }
}
