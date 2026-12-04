package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.HttpClient
import io.ktor.http.Url
import io.ktor.http.hostWithPortIfSpecified
import io.ktor.http.parseUrl
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapNotNull
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.StreamingApi
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.entity.InstanceV2Entity
import zone.thewired.droid.protocol.activitypub.streaming.StreamConnection
import zone.thewired.droid.protocol.activitypub.streaming.StreamFrame
import zone.thewired.droid.protocol.activitypub.streaming.StreamFrameParser

/** The tag of every line the stream logs. */
private const val LOG_TAG = "streaming"

/** The path of the instance document that names the streaming origin. */
private const val INSTANCE_PATH = "/api/v2/instance"

/**
 * Whether [url] itself names a host. Asked of the text, because the URL parser fills in `localhost`
 * for a URL that names none.
 */
private fun namesHost(url: String): Boolean {
    val first = url.substringAfter("://").firstOrNull()
    return first != null && first !in "/:?#"
}

/**
 * Live updates through the Mastodon streaming API, over one WebSocket that is opened again when it drops,
 * and reports each reconnection as [StreamEvent.Reconnected].
 *
 * It takes the HTTP client and the token itself because a stream is a connection of its own, not a request;
 * the token stays inside this class and its connection.
 *
 * It connects only when the server has the streaming capability, to the streaming origin the server names
 * in its instance document.
 */
internal class ActivityPubStreaming(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the stream is opened for. */
    val account: AccountKey,
    /** What the account's server can do; without [Capability.Streaming] no connection is opened. */
    val capabilities: Capabilities,
    /** The HTTP client the connection is opened with; it has the WebSockets plugin installed. */
    val http: HttpClient,
    /** The account's token; sent only to its own server and never logged. */
    val token: String,
    /** The URL scheme of the connection; only tests use anything but the default. */
    val scheme: String = "wss",
) : StreamingApi {
    override fun events(): Flow<StreamEvent> {
        if (!capabilities.has(Capability.Streaming)) {
            api.log.log(level = LogLevel.Debug, tag = LOG_TAG, message = "server has no streaming; not connecting")
            return emptyFlow()
        }
        return flow {
            val origin = streamingOrigin()
            api.log.log(level = LogLevel.Debug, tag = LOG_TAG, message = "connecting to ${Url(origin).host}")
            emitAll(
                StreamConnection(http = http, origin = origin, token = token)
                    .frames()
                    .mapNotNull { frame ->
                        when (frame) {
                            is StreamFrame.Text -> {
                                StreamFrameParser.parse(frame = frame.text, localHost = account.server.host)
                            }

                            StreamFrame.Reopened -> {
                                StreamEvent.Reconnected
                            }
                        }
                    },
            )
        }
    }

    /**
     * The origin the server names in its instance document when it uses this stream's [scheme], else the
     * account's own host and port.
     */
    private suspend fun streamingOrigin(): String {
        val outcome = api.get<InstanceV2Entity>(INSTANCE_PATH)
        val named =
            if (outcome is Outcome.Success) {
                outcome.value.body.configuration
                    ?.urls
                    ?.streaming
            } else {
                null
            }
        val url = named?.takeIf { namesHost(it) }?.let { parseUrl(it) }?.takeIf { it.protocol.name == scheme }
        return url?.let { "$scheme://${it.hostWithPortIfSpecified}" } ?: fallbackOrigin()
    }

    /** The account's own host and port under this stream's [scheme]. */
    private fun fallbackOrigin(): String =
        "$scheme://${account.server.host}${account.server.port?.let { ":$it" }.orEmpty()}"
}
