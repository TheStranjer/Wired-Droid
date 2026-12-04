package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.ScrobbleApi
import zone.thewired.droid.core.protocol.session.ScrobbleDraft
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.entity.ScrobbleEntity
import zone.thewired.droid.protocol.activitypub.api.withCursor
import zone.thewired.droid.protocol.activitypub.mapping.toScrobble

/** The path a listen is posted to. */
private const val SCROBBLE_PATH = "/api/v1/pleroma/scrobble"

/** The start of the path of one account's listens. */
private const val ACCOUNTS_PATH = "/api/v1/pleroma/accounts"

/** How many listens a page asks for when the caller names no number. */
private const val PAGE_SIZE = "20"

/** Listens through the Pleroma dialect's scrobble endpoints. */
internal class ActivityPubScrobbles(
    /** The client every call goes through. */
    private val api: ApiClient,
    /** The account the calls are made for. */
    account: AccountKey,
    /** What the account's server can do; listens need [Capability.Scrobbles]. */
    private val capabilities: Capabilities,
) : ScrobbleApi {
    /** The host of the account's own server, which decides how handles are written. */
    private val localHost: String = account.server.host

    override suspend fun scrobble(draft: ScrobbleDraft): Outcome<Scrobble> {
        if (!capabilities.has(Capability.Scrobbles)) return unsupported()
        val visibility =
            draft.visibility.toScrobbleWire() ?: return Outcome.Failure(SessionError.Unsupported(capability = null))
        return api
            .postJson<ScrobbleEntity>(path = SCROBBLE_PATH, body = draft.toJson(visibility))
            .map { it.body.toScrobble(localHost) }
    }

    override suspend fun scrobbles(
        accountId: String,
        cursor: Cursor?,
        limit: Int?,
    ): Outcome<Page<Scrobble>> {
        if (!capabilities.has(Capability.Scrobbles)) return unsupported()
        val path = "$ACCOUNTS_PATH/${accountId.encodeURLPathPart()}/scrobbles"
        val query = mapOf("limit" to (limit?.toString() ?: PAGE_SIZE)).withCursor(cursor)
        return api.get<List<ScrobbleEntity>>(path = path, query = query).map { response ->
            Page(
                items = response.body.map { it.toScrobble(localHost) },
                next = response.next,
                previous = response.previous,
            )
        }
    }
}

/** The failure of a call the server cannot answer. */
private fun unsupported(): Outcome.Failure =
    Outcome.Failure(SessionError.Unsupported(capability = Capability.Scrobbles))

/** The JSON body that posts this draft with the wire [visibility]; blank optional fields are left out. */
private fun ScrobbleDraft.toJson(visibility: String): JsonObject =
    buildJsonObject {
        put(key = "title", value = title)
        if (artist.isNotBlank()) put(key = "artist", value = artist)
        if (album.isNotBlank()) put(key = "album", value = album)
        lengthMillis?.let { put(key = "length", value = it) }
        if (externalLink.isNotBlank()) put(key = "externalLink", value = externalLink)
        put(key = "visibility", value = visibility)
    }

/** The wire name of this visibility for a listen, or null for one a listen cannot have. */
private fun Visibility.toScrobbleWire(): String? =
    when (this) {
        Visibility.Public -> "public"
        Visibility.Unlisted -> "unlisted"
        Visibility.FollowersOnly -> "private"
        Visibility.Direct -> "direct"
        Visibility.LocalOnly -> null
    }
