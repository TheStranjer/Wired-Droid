package zone.thewired.droid.protocol.activitypub.streaming

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.WebSocketException
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import zone.thewired.droid.core.model.ServerAddress
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** The path of the streaming endpoint, with the one stream this client opens. */
private const val STREAMING_PATH = "/api/v1/streaming?stream=user"

/** The longest wait between two connection attempts, in seconds. */
private const val MAX_DELAY_SECONDS = 60L

/** The attempt count after which the wait stops doubling (2^6 is already past the maximum). */
private const val MAX_DOUBLINGS = 6

/** Matches the status code of a refused handshake, however the HTTP engine words its message. */
private val REJECTED_STATUS = Regex("""(?<=[\s'])40[13](?=[\s'.]|\z)""")

/** How one connection ended. */
private enum class Ending {
    /** The server closed it, or the network failed; trying again may work. */
    Ended,

    /** The server refused the token; trying again cannot work. */
    Rejected,
}

/** The wait before the next attempt after [failures] attempts in a row without a frame: 1, 2, 4 ... 60 seconds. */
internal fun reconnectDelay(failures: Int): Duration =
    (1L shl failures.coerceAtMost(MAX_DOUBLINGS)).coerceAtMost(MAX_DELAY_SECONDS).seconds

/**
 * The streaming connection of one account: opens the socket, hands out its text frames
 * and opens it again, after a growing wait, whenever it ends.
 *
 * The token travels only in the `Sec-WebSocket-Protocol` header, which is how the streaming API takes it;
 * it is never part of the URL and never logged.
 */
internal class StreamConnection(
    /** The HTTP client the socket is opened with. */
    private val http: HttpClient,
    /** The server whose streaming endpoint is opened. */
    server: ServerAddress,
    /** The account's token; sent only in the handshake header. */
    private val token: String,
    /** The URL scheme, `wss` outside tests. */
    scheme: String,
) {
    /** The streaming URL: no token, only the stream to open. */
    private val url: String = "$scheme://${server.host}${server.port?.let { ":$it" }.orEmpty()}$STREAMING_PATH"

    /**
     * The text of every frame the server sends, across reconnections.
     *
     * Ends only when the server refuses the token (status 401 or 403) or the collector stops.
     */
    fun texts(): Flow<String> =
        flow {
            var failures = 0
            var isRejected = false
            while (!isRejected) {
                var hasFrames = false
                isRejected =
                    connectOnce { text ->
                        hasFrames = true
                        emit(text)
                    } == Ending.Rejected
                if (!isRejected) {
                    if (hasFrames) failures = 0
                    delay(reconnectDelay(failures))
                    failures++
                }
            }
        }

    /** Opens the socket once and passes each text frame to [onText] until the connection ends. */
    private suspend fun connectOnce(onText: suspend (String) -> Unit): Ending =
        try {
            http.webSocket(
                urlString = url,
                request = { header(key = HttpHeaders.SecWebSocketProtocol, value = token) },
            ) {
                for (frame in incoming) {
                    if (frame is Frame.Text) onText(frame.readText())
                }
            }
            Ending.Ended
        } catch (failure: WebSocketException) {
            endingOf(failure)
        } catch (failure: IOException) {
            endingOf(failure)
        }

    /** [Ending.Rejected] when [failure] or what caused it says the handshake was answered 401 or 403. */
    private fun endingOf(failure: Throwable): Ending =
        if (generateSequence(failure) { it.cause }.any { REJECTED_STATUS.containsMatchIn(it.message.orEmpty()) }) {
            Ending.Rejected
        } else {
            Ending.Ended
        }
}
