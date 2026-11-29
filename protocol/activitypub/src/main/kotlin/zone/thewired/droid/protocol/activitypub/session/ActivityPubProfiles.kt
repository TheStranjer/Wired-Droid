package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.encodeURLPathPart
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.ProfileApi
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.Response
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.api.entity.RelationshipEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.api.withCursor
import zone.thewired.droid.protocol.activitypub.mapping.toPost
import zone.thewired.droid.protocol.activitypub.mapping.toProfile
import zone.thewired.droid.protocol.activitypub.mapping.toRelationship

/** How many posts a page of an account's posts asks for. */
private const val PAGE_SIZE = "20"

/** The start of every path that concerns one account. */
private const val ACCOUNTS_PATH = "/api/v1/accounts"

/** Profiles and following through the Mastodon client API. */
internal class ActivityPubProfiles(
    /** The client every call goes through. */
    private val api: ApiClient,
    /** The account the calls are made for. */
    account: AccountKey,
) : ProfileApi {
    /** The host of the account's own server, which decides how handles are written. */
    private val localHost: String = account.server.host

    override suspend fun profile(accountId: String): Outcome<Profile> =
        api
            .get<AccountEntity>(path = "$ACCOUNTS_PATH/${accountId.encodeURLPathPart()}")
            .map { it.body.toProfile(localHost) }

    override suspend fun posts(
        accountId: String,
        cursor: Cursor?,
    ): Outcome<Page<Post>> {
        val path = "$ACCOUNTS_PATH/${accountId.encodeURLPathPart()}/statuses"
        val query = mapOf("limit" to PAGE_SIZE).withCursor(cursor)
        return api.get<List<StatusEntity>>(path = path, query = query).map { it.toPage(localHost) }
    }

    override suspend fun relationship(accountId: String): Outcome<Relationship> =
        when (
            val answer =
                api.get<List<RelationshipEntity>>(
                    path = "$ACCOUNTS_PATH/relationships",
                    query =
                        mapOf("id[]" to accountId),
                )
        ) {
            is Outcome.Failure -> {
                answer
            }

            is Outcome.Success -> {
                answer.value.body
                    .firstOrNull()
                    ?.let { Outcome.Success(it.toRelationship()) }
                    ?: Outcome.Failure(SessionError.NotFound)
            }
        }

    override suspend fun setFollowing(
        accountId: String,
        follow: Boolean,
    ): Outcome<Relationship> {
        val action = if (follow) "follow" else "unfollow"
        return api
            .post<RelationshipEntity>(path = "$ACCOUNTS_PATH/${accountId.encodeURLPathPart()}/$action")
            .map { it.body.toRelationship() }
    }
}

/** This answer as a page of posts, with the paging cursors the server sent. */
private fun Response<List<StatusEntity>>.toPage(localHost: String): Page<Post> =
    Page(items = body.map { it.toPost(localHost) }, next = next, previous = previous)
