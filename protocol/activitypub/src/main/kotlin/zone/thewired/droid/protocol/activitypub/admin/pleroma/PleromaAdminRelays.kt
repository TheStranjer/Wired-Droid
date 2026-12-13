package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import zone.thewired.droid.core.protocol.admin.AdminRelay
import zone.thewired.droid.core.protocol.admin.AdminRelaysApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.admin.PLEROMA_ADMIN_ROOT
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.decodeBody

/** Where the admin API keeps relays. */
private const val RELAY_PATH = "$PLEROMA_ADMIN_ROOT/relay"

/** The field that names the relay in a request. */
private const val URL_FIELD = "relay_url"

/** The Pleroma dialect's relays, through [api]. */
internal class PleromaAdminRelays(
    /** Calls the server. */
    private val api: ApiClient,
) : AdminRelaysApi {
    override suspend fun relays(): Outcome<List<AdminRelay>> =
        api
            .get<RelaysEntity>(path = RELAY_PATH)
            .map { response -> response.body.relays.map { it.toRelay() } }

    override suspend fun follow(address: String): Outcome<AdminRelay> {
        val body = JsonObject(mapOf(URL_FIELD to JsonPrimitive(httpsAddress(address))))
        return api
            .postJson<RelayEntity>(path = RELAY_PATH, body = body)
            .map { it.body.toRelay() }
    }

    override suspend fun unfollow(
        actor: String,
        isForced: Boolean,
    ): Outcome<Unit> {
        val body = JsonObject(mapOf(URL_FIELD to JsonPrimitive(actor), "force" to JsonPrimitive(isForced)))
        val answer =
            api.execute(method = HttpMethod.Delete, path = RELAY_PATH, decode = { decodeBody<Unit>(it) }) {
                setBody(TextContent(text = body.toString(), contentType = ContentType.Application.Json))
            }
        return answer.map { it.body }
    }
}

/** This relay in the neutral model. */
internal fun RelayEntity.toRelay(): AdminRelay = AdminRelay(actor = actor, isFollowedBack = isFollowedBack)
