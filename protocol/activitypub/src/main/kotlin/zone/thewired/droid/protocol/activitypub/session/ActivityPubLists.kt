package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.ListApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.TimelineList
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.delete
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.api.entity.ListEntity
import zone.thewired.droid.protocol.activitypub.api.pageQuery
import zone.thewired.droid.protocol.activitypub.api.putJson
import zone.thewired.droid.protocol.activitypub.mapping.toAuthor
import zone.thewired.droid.protocol.activitypub.mapping.toTimelineList

/** The path of the lists API. */
private const val LISTS_PATH = "/api/v1/lists"

/** The path of the account search. */
private const val SEARCH_PATH = "/api/v1/accounts/search"

/** How many followed accounts a member search returns. */
private const val SEARCH_LIMIT = "10"

/** The name of the parameter that names the accounts to add or remove; the brackets are part of it. */
private const val ACCOUNT_IDS = "account_ids[]"

/** Lists through the Mastodon client API, which every supported server has. */
internal class ActivityPubLists(
    /** The client every call goes through. */
    private val api: ApiClient,
    /** The account the calls are made for. */
    account: AccountKey,
) : ListApi {
    /** The host of the account's own server, which decides how handles are written. */
    private val localHost: String = account.server.host

    override suspend fun lists(): Outcome<List<TimelineList>> =
        api.get<List<ListEntity>>(LISTS_PATH).map { response -> response.body.map { it.toTimelineList() } }

    override suspend fun create(title: String): Outcome<TimelineList> =
        api
            .post<ListEntity>(path = LISTS_PATH, form = mapOf("title" to listOf(title)))
            .map { it.body.toTimelineList() }

    override suspend fun rename(
        listId: String,
        title: String,
    ): Outcome<TimelineList> =
        api
            .putJson<ListEntity>(path = listPath(listId), body = buildJsonObject { put(key = "title", value = title) })
            .map { it.body.toTimelineList() }

    override suspend fun delete(listId: String): Outcome<Unit> = api.delete<Unit>(listPath(listId)).map { }

    override suspend fun members(
        listId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> =
        api
            .get<List<AccountEntity>>(path = accountsPath(listId), query = pageQuery(cursor))
            .map { response ->
                Page(
                    items = response.body.map { it.toAuthor(localHost) },
                    next = response.next,
                    previous = response.previous,
                )
            }

    override suspend fun addMember(
        listId: String,
        accountId: String,
    ): Outcome<Unit> =
        api.post<Unit>(path = accountsPath(listId), form = mapOf(ACCOUNT_IDS to listOf(accountId))).map { }

    override suspend fun removeMember(
        listId: String,
        accountId: String,
    ): Outcome<Unit> =
        api.delete<Unit>(path = accountsPath(listId), query = mapOf(ACCOUNT_IDS to listOf(accountId))).map { }

    override suspend fun followedAccounts(query: String): Outcome<List<Author>> =
        api
            .get<List<AccountEntity>>(path = SEARCH_PATH, query = followedQuery(query))
            .map { response -> response.body.map { it.toAuthor(localHost) } }
}

/** The query that searches the accounts the reader follows for [text]. */
private fun followedQuery(text: String): Map<String, String> =
    mapOf("q" to text, "following" to "true", "limit" to SEARCH_LIMIT)

/** The path of the list [listId]. */
private fun listPath(listId: String): String = "$LISTS_PATH/${listId.encodeURLPathPart()}"

/** The path of the accounts on the list [listId]. */
private fun accountsPath(listId: String): String = "${listPath(listId)}/accounts"
