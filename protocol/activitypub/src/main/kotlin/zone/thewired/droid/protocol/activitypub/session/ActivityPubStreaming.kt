package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.StreamingApi
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.streaming.StreamConnection
import zone.thewired.droid.protocol.activitypub.streaming.StreamFrameParser

/**
 * Live updates through the Mastodon streaming API, over one WebSocket that is opened again when it drops.
 *
 * It takes the HTTP client and the token itself because a stream is a connection of its own, not a request;
 * the token stays inside this class and its connection.
 */
internal class ActivityPubStreaming(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the stream is opened for. */
    val account: AccountKey,
    /** The HTTP client the connection is opened with; it has the WebSockets plugin installed. */
    val http: HttpClient,
    /** The account's token; sent only to its own server and never logged. */
    val token: String,
    /** The URL scheme of the connection; only tests use anything but the default. */
    val scheme: String = "wss",
) : StreamingApi {
    /** The connection to the account's server. */
    private val connection = StreamConnection(http = http, server = account.server, token = token, scheme = scheme)

    override fun events(): Flow<StreamEvent> =
        connection.texts().mapNotNull { StreamFrameParser.parse(frame = it, localHost = account.server.host) }
}
