package zone.thewired.droid.core.trackinfo

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.Url
import io.ktor.http.isSuccess
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

/** How long one lookup request may take. */
private val REQUEST_TIMEOUT = 10.seconds

/** Who the requests say they come from; some services refuse anonymous clients. */
public const val TRACK_LOOKUP_USER_AGENT: String = "WiredDroid/1 (+https://github.com/TheStranjer/Wired-Droid)"

/** The JSON reader for service answers: lenient, because services add fields. */
private val LOOKUP_JSON = Json { ignoreUnknownKeys = true }

/**
 * A [TrackLookup] that reads a web service over [http]. Subclasses implement [resolve] with [fetchText] and
 * [decodeJson]; this class logs each step to [log] and turns failures into [LookupResult.Failed].
 */
public abstract class HttpTrackLookup(
    /** The client every request goes through. */
    private val http: HttpClient,
    /** Where the steps are noted. */
    private val log: LogSink,
) : TrackLookup {
    final override suspend fun lookup(url: Url): LookupResult {
        note("lookup started: $url")
        val result = resolve(url)
        note("lookup ended: ${result::class.simpleName.orEmpty()}")
        return result
    }

    /** What [url] plays; the subclass's own work. */
    protected abstract suspend fun resolve(url: Url): LookupResult

    /**
     * The body of a GET of [address] with the extra [headers], or null when the request failed, timed out or
     * answered anything but 2xx; the reason is logged.
     */
    protected suspend fun fetchText(
        address: String,
        headers: Map<String, String> = emptyMap(),
    ): String? =
        try {
            val body = withTimeoutOrNull(REQUEST_TIMEOUT) { requestBody(address = address, headers = headers) }
            if (body == null) note("no body from $address")
            body
        } catch (failure: IOException) {
            note("request failed: ${failure::class.simpleName.orEmpty()}")
            null
        }

    /** [text] decoded with [strategy], or null when it is not that shape; the reason is logged. */
    protected fun <T> decodeJson(
        strategy: DeserializationStrategy<T>,
        text: String,
    ): T? =
        try {
            LOOKUP_JSON.decodeFromString(strategy, text)
        } catch (failure: SerializationException) {
            note("unreadable answer: ${failure::class.simpleName.orEmpty()}")
            null
        } catch (failure: IllegalArgumentException) {
            note("unreadable answer: ${failure::class.simpleName.orEmpty()}")
            null
        }

    /** The body of a 2xx answer to a GET of [address] with [headers], or null for any other status. */
    private suspend fun requestBody(
        address: String,
        headers: Map<String, String>,
    ): String? {
        val response =
            http.get(address) {
                header(key = HttpHeaders.UserAgent, value = TRACK_LOOKUP_USER_AGENT)
                headers.forEach { (key, value) -> header(key = key, value = value) }
            }
        if (response.status.isSuccess()) return response.bodyAsText()
        note("answer ${response.status.value}")
        return null
    }

    /** Writes one step to the log under this lookup's name. */
    private fun note(message: String) {
        log.log(level = LogLevel.Debug, tag = "TrackLookup:$name", message = message)
    }
}
