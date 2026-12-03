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
import zone.thewired.droid.protocol.activitypub.api.withCursor
import zone.thewired.droid.protocol.activitypub.mapping.toAuthor
import zone.thewired.droid.protocol.activitypub.mapping.toReaction

/** The path of one status in the Mastodon API, which the list names are appended to. */
private const val MASTODON_STATUS_PATH = "/api/v1/statuses/"

/** The path of one status in the Pleroma extensions, which the list names are appended to. */
private const val PLEROMA_STATUS_PATH = "/api/v1/pleroma/statuses/"

/** How many entries one page asks for. */
private const val PAGE_SIZE = "40"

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
     * Pleroma-dialect servers (which always have local-only posts, the same test `quoteParameter()` makes when
     * publishing) list quotes under their extension path.
     */
    suspend fun quotedBy(
        postId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> {
        if (!capabilities.has(Capability.QuotePosting)) {
            return Outcome.Failure(SessionError.Unsupported(capability = Capability.QuotePosting))
        }
        val base = if (capabilities.has(Capability.LocalOnlyPosts)) PLEROMA_STATUS_PATH else MASTODON_STATUS_PATH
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

    /** The query of the page starting at [cursor]. */
    private fun pageQuery(cursor: Cursor?): Map<String, String> = mapOf("limit" to PAGE_SIZE).withCursor(cursor)
}
