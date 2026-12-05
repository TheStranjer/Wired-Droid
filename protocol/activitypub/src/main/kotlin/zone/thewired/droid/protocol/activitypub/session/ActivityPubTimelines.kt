package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.encodeURLPathPart
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Marker
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.PostThread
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

/** Timelines, threads and the home marker through the Mastodon client API. */
internal class ActivityPubTimelines(
    /** The client every call goes through. */
    private val api: ApiClient,
    /** The account the calls are made for. */
    account: AccountKey,
    /** What the server can do; decides whether it keeps a home marker. */
    capabilities: Capabilities,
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
    ): Outcome<Page<Post>> =
        api
            .get<List<StatusEntity>>(path = kind.path(), query = kind.query().withCursor(cursor))
            .map { it.toPage(localHost) }

    override suspend fun post(postId: String): Outcome<Post> =
        api.get<StatusEntity>(path = statusPath(postId)).map { it.body.toPost(localHost) }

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
private fun statusPath(postId: String): String = "/api/v1/statuses/${postId.encodeURLPathPart()}"
