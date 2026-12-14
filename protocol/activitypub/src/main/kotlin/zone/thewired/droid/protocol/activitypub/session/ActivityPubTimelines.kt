package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.encodeURLPathPart
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Marker
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineApi
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.PAGE_SIZE
import zone.thewired.droid.protocol.activitypub.api.Response
import zone.thewired.droid.protocol.activitypub.api.entity.ContextEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.api.withCursor
import zone.thewired.droid.protocol.activitypub.mapping.toPost
import zone.thewired.droid.protocol.activitypub.mapping.toThread

/** The path of the public timeline, shared by the local and the federated one. */
private const val PUBLIC_PATH = "/api/v1/timelines/public"

/** The path of the server's ranked discovery timeline. */
private const val CONNECTED_PATH = "/api/v1/wired/timelines/connected"

/** The path of the server's trending posts. */
private const val TRENDING_PATH = "/api/v1/trends/statuses"

/** The path of the statuses, read several at once by id. */
private const val STATUSES_PATH = "/api/v1/statuses"

/** The most ids one request for statuses may carry. */
private const val MAX_POSTS_PER_REQUEST = 40

/**
 * Reads the posts [ids] through [api] in requests the server will take, stopping at the first that fails,
 * and gives those the server still has in the order of [ids].
 */
private suspend fun readPosts(
    api: ApiClient,
    ids: List<String>,
    localHost: String,
): Outcome<List<Post>> {
    val posts = mutableListOf<Post>()
    for (chunk in ids.chunked(MAX_POSTS_PER_REQUEST)) {
        val repeated = mapOf("id[]" to chunk)
        when (val answer = api.get<List<StatusEntity>>(path = STATUSES_PATH, repeated = repeated)) {
            is Outcome.Success -> answer.value.body.mapTo(posts) { it.toPost(localHost) }
            is Outcome.Failure -> return answer
        }
    }
    val byId = posts.associateBy { it.id }
    return Outcome.Success(ids.mapNotNull { byId[it] })
}

/** Timelines, threads and the home marker through the Mastodon client API. */
internal class ActivityPubTimelines(
    /** The client every call goes through. */
    private val api: ApiClient,
    /** The account the calls are made for. */
    account: AccountKey,
    /** What the server can do; decides whether it keeps a home marker, a Connected timeline and trending posts. */
    private val capabilities: Capabilities,
) : TimelineApi {
    /** The host of the account's own server, which decides how handles are written. */
    private val localHost: String = account.server.host

    /** Reads and moves how far the account has read its home timeline. */
    private val marker = ActivityPubHomeMarker(api = api, capabilities = capabilities)

    override suspend fun homeMarker(): Outcome<Marker?> = marker.read()

    override suspend fun saveHomeMarker(entryId: String): Outcome<Marker?> = marker.save(entryId)

    override suspend fun timeline(
        kind: TimelineKind,
        cursor: Cursor?,
    ): Outcome<Page<Post>> {
        val needed = kind.requiredCapability()
        if (needed != null && !capabilities.has(needed)) {
            return Outcome.Failure(SessionError.Unsupported(capability = needed))
        }
        return api
            .get<List<StatusEntity>>(path = kind.path(), query = kind.query().withCursor(cursor))
            .map { it.toPage(localHost) }
    }

    override suspend fun post(postId: String): Outcome<Post> =
        api.get<StatusEntity>(path = statusPath(postId)).map { it.body.toPost(localHost) }

    override suspend fun posts(ids: List<String>): Outcome<List<Post>> =
        readPosts(api = api, ids = ids, localHost = localHost)

    override suspend fun thread(postId: String): Outcome<PostThread> {
        val path = statusPath(postId)
        return when (val focus = api.get<StatusEntity>(path = path)) {
            is Outcome.Failure -> {
                focus
            }

            is Outcome.Success -> {
                api.get<ContextEntity>(path = "$path/context").map {
                    it.body.toThread(focus = focus.value.body.toPost(localHost), localHost = localHost)
                }
            }
        }
    }
}

/** The API path that lists this kind of timeline. */
private fun TimelineKind.path(): String =
    when (this) {
        TimelineKind.Home -> "/api/v1/timelines/home"
        TimelineKind.Local, TimelineKind.Federated -> PUBLIC_PATH
        TimelineKind.Bookmarks -> "/api/v1/bookmarks"
        is TimelineKind.Hashtag -> "/api/v1/timelines/tag/${name.encodeURLPathPart()}"
        is TimelineKind.List -> "/api/v1/timelines/list/${id.encodeURLPathPart()}"
        TimelineKind.Connected -> CONNECTED_PATH
        TimelineKind.Trending -> TRENDING_PATH
    }

/** The capability the server needs to serve this kind of timeline, or null when every server serves it. */
private fun TimelineKind.requiredCapability(): Capability? =
    when (this) {
        TimelineKind.Connected -> Capability.ConnectedTimeline

        TimelineKind.Trending -> Capability.TrendingPosts

        TimelineKind.Home, TimelineKind.Local, TimelineKind.Federated, TimelineKind.Bookmarks,
        is TimelineKind.Hashtag, is TimelineKind.List,
        -> null
    }

/** The query parameters that select this kind of timeline, before any cursor. */
private fun TimelineKind.query(): Map<String, String> =
    if (this == TimelineKind.Local) {
        mapOf("limit" to PAGE_SIZE, "local" to "true")
    } else {
        mapOf("limit" to PAGE_SIZE)
    }

/** This answer as a page of posts, with the paging cursors the server sent. */
private fun Response<List<StatusEntity>>.toPage(localHost: String): Page<Post> =
    Page(items = body.map { it.toPost(localHost) }, next = next, previous = previous)

/** The API path of the status [postId]. */
private fun statusPath(postId: String): String = "$STATUSES_PATH/${postId.encodeURLPathPart()}"
