package zone.thewired.droid.protocol.activitypub.api

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.accept
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.Parameters
import io.ktor.http.content.PartData
import io.ktor.http.content.TextContent
import io.ktor.http.isSuccess
import kotlinx.coroutines.delay
import kotlinx.io.IOException
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.serializer
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** The tag of every line this client logs. */
private const val LOG_TAG = "api"

/** What the log says for a request that got no answer. */
private const val NO_ANSWER = "no answer"

/** The JSON a [Unit] answer is read from, whatever the server sent. */
private const val EMPTY_OBJECT = "{}"

/** The longest wait, in seconds, a GET sits out by itself before trying again. */
private const val MAX_RETRY_WAIT_SECONDS = 30L

/**
 * The one way every area of an account's session talks to its server (decision 3).
 *
 * Each call carries the account's token, answers with an [Outcome] instead of throwing,
 * and logs one line with the method, path, status and duration; never the query,
 * the headers, the body or the token. A failed call logs a second line with the kind of failure; for a
 * [SessionError.Server] it adds the status and the server's capped error message.
 */
internal class ApiClient(
    private val http: HttpClient,
    private val server: ServerAddress,
    private val token: String,
    /** Where this client, and the areas built on it, write their breadcrumbs. */
    val log: LogSink,
    private val timeSource: TimeSource = TimeSource.Monotonic,
    /** Tells the time a rate limit's reset is measured from. */
    private val clock: Clock = Clock.System,
    /** Called once for every answer that refuses the token (HTTP 401). */
    private val onUnauthorized: () -> Unit = {},
) {
    /**
     * Reads [path] with the query parameters [query] and [repeated], each name sent once per value, as `types[]`
     * needs, and decodes the answer as a [T].
     */
    suspend inline fun <reified T : Any> get(
        path: String,
        query: Map<String, String> = emptyMap(),
        repeated: Map<String, List<String>> = emptyMap(),
    ): Outcome<Response<T>> =
        execute(method = HttpMethod.Get, path = path, decode = { decodeBody<T>(it) }) {
            query.forEach { (name, value) -> url.parameters.append(name = name, value = value) }
            repeated.forEach { (name, values) -> url.parameters.appendAll(name = name, values = values) }
        }

    /** Posts [form] to [path] as a form and decodes the answer as a [T]. */
    suspend inline fun <reified T : Any> post(
        path: String,
        form: Map<String, List<String>> = emptyMap(),
    ): Outcome<Response<T>> =
        execute(method = HttpMethod.Post, path = path, decode = { decodeBody<T>(it) }) {
            setBody(FormDataContent(formParameters(form)))
        }

    /** Posts [body] to [path] as JSON, with the extra request [headers], and decodes the answer as a [T]. */
    suspend inline fun <reified T : Any> postJson(
        path: String,
        body: JsonElement,
        headers: Map<String, String> = emptyMap(),
    ): Outcome<Response<T>> =
        execute(method = HttpMethod.Post, path = path, decode = { decodeBody<T>(it) }) {
            headers.forEach { (name, value) -> header(key = name, value = value) }
            setBody(TextContent(text = body.toString(), contentType = ContentType.Application.Json))
        }

    /** Patches [path] with [body] as JSON and decodes the answer as a [T]. */
    suspend inline fun <reified T : Any> patchJson(
        path: String,
        body: JsonElement,
    ): Outcome<Response<T>> =
        execute(method = HttpMethod.Patch, path = path, decode = { decodeBody<T>(it) }) {
            setBody(TextContent(text = body.toString(), contentType = ContentType.Application.Json))
        }

    /** Puts [body] to [path] as JSON and decodes the answer as a [T]. */
    suspend inline fun <reified T : Any> putJson(
        path: String,
        body: JsonElement,
    ): Outcome<Response<T>> =
        execute(method = HttpMethod.Put, path = path, decode = { decodeBody<T>(it) }) {
            setBody(TextContent(text = body.toString(), contentType = ContentType.Application.Json))
        }

    /** Puts an empty body to [path] and decodes the answer as a [T]. */
    suspend inline fun <reified T : Any> put(path: String): Outcome<Response<T>> =
        execute(method = HttpMethod.Put, path = path, decode = { decodeBody<T>(it) })

    /** Deletes [path] and decodes the answer as a [T]; use [Unit] when the answer is ignored. */
    suspend inline fun <reified T : Any> delete(path: String): Outcome<Response<T>> =
        execute(method = HttpMethod.Delete, path = path, decode = { decodeBody<T>(it) })

    /** Posts [parts] to [path] as a multipart form, for uploads, and returns the answer as JSON. */
    suspend fun postMultipart(
        path: String,
        parts: List<PartData>,
    ): Outcome<Response<JsonElement>> =
        execute(method = HttpMethod.Post, path = path, decode = { parseJsonStructure(it) }) {
            setBody(MultiPartFormDataContent(parts))
        }

    /** Patches [path] with [parts] as a multipart form, for profile changes, and returns the answer as JSON. */
    suspend fun patchMultipart(
        path: String,
        parts: List<PartData>,
    ): Outcome<Response<JsonElement>> =
        execute(method = HttpMethod.Patch, path = path, decode = { parseJsonStructure(it) }) {
            setBody(MultiPartFormDataContent(parts))
        }

    /**
     * Sends a request and turns the answer into an outcome: [decode] reads a 2xx body,
     * [configure] adds the query or body. Logs the result. A GET that is rate limited for a known wait
     * of at most 30 seconds waits it out and is sent once more.
     */
    suspend fun <T> execute(
        method: HttpMethod,
        path: String,
        decode: (String) -> T,
        configure: HttpRequestBuilder.() -> Unit = {},
    ): Outcome<Response<T>> {
        val first = sendOnce(method = method, path = path, decode = decode, configure = configure)
        val wait = first.shortRateLimit()?.takeIf { method == HttpMethod.Get } ?: return first
        log.log(
            level = LogLevel.Debug,
            tag = LOG_TAG,
            message = "${method.value} $path rate limited, retrying in ${wait}s",
        )
        delay(wait.seconds)
        return sendOnce(method = method, path = path, decode = decode, configure = configure)
    }

    /** Sends one request, logs how it went and returns its outcome. */
    private suspend fun <T> sendOnce(
        method: HttpMethod,
        path: String,
        decode: (String) -> T,
        configure: HttpRequestBuilder.() -> Unit,
    ): Outcome<Response<T>> {
        val started = timeSource.markNow()
        // The status of the answer, or null when none came, and the outcome it stands for.
        val (status, outcome) =
            try {
                val response =
                    http.request(urlString = server.origin + path) {
                        this.method = method
                        bearerAuth(token)
                        accept(ContentType.Application.Json)
                        configure()
                    }
                response.status.value to interpret(response = response, decode = decode, clock = clock)
            } catch (e: IOException) {
                null to Outcome.Failure(SessionError.Network(detail = e.message.orEmpty()))
            }
        if (outcome is Outcome.Failure && outcome.error == SessionError.Unauthorized) onUnauthorized()
        val millis = started.elapsedNow().inWholeMilliseconds
        log.log(
            level = LogLevel.Info,
            tag = LOG_TAG,
            message = "${method.value} $path -> ${status ?: NO_ANSWER} in ${millis}ms",
        )
        if (outcome is Outcome.Failure) {
            val reason = outcome.error.logReason()
            log.log(level = LogLevel.Warn, tag = LOG_TAG, message = "${method.value} $path failed: $reason")
        }
        return outcome
    }
}

/**
 * The outcome [response] stands for: its decoded body and page cursors, or the failure its status means,
 * with any rate-limit wait measured from the time [clock] tells.
 */
private suspend fun <T> interpret(
    response: HttpResponse,
    decode: (String) -> T,
    clock: Clock,
): Outcome<Response<T>> {
    if (!response.status.isSuccess()) return Outcome.Failure(failureOf(response, now = clock.now()))
    val links = response.headers.getAll(HttpHeaders.Link).orEmpty()
    return try {
        val body = decode(response.bodyAsText())
        Outcome.Success(Response(body = body, next = nextCursor(links), previous = previousCursor(links)))
    } catch (ignored: SerializationException) {
        Outcome.Failure(unreadableAnswer(status = response.status.value))
    }
}

/** Deletes [path] with the repeated query parameters [query] and decodes the answer as a [T]. */
internal suspend inline fun <reified T : Any> ApiClient.delete(
    path: String,
    query: Map<String, List<String>>,
): Outcome<Response<T>> =
    execute(method = HttpMethod.Delete, path = path, decode = { decodeBody<T>(it) }) {
        query.forEach { (name, values) -> values.forEach { url.parameters.append(name = name, value = it) } }
    }

/** What the log says of this failure: its kind, and for a server error also the status and the message. */
private fun SessionError.logReason(): String {
    val kind = this::class.simpleName.orEmpty()
    return if (this is SessionError.Server) "$kind $status $message" else kind
}

/** The wait of a rate limit that is known and short enough to sit out, or null. */
private fun Outcome<*>.shortRateLimit(): Long? =
    ((this as? Outcome.Failure)?.error as? SessionError.RateLimited)
        ?.retryAfterSeconds
        ?.takeIf { it <= MAX_RETRY_WAIT_SECONDS }

/** [values] as form parameters. */
internal fun formParameters(values: Map<String, List<String>>): Parameters =
    Parameters.build { values.forEach { (name, list) -> appendAll(name = name, values = list) } }

/** [text] decoded as a [T]; any text becomes [Unit] when [T] is [Unit]. */
internal inline fun <reified T : Any> decodeBody(text: String): T = decodeBody(strategy = serializer<T>(), text = text)

/** [text] decoded with [strategy]; for the [Unit] serializer any text, even none, reads as an empty object. */
internal fun <T> decodeBody(
    strategy: DeserializationStrategy<T>,
    text: String,
): T {
    val isUnit = strategy.descriptor.serialName == Unit.serializer().descriptor.serialName
    return ApiJson.decodeFromString(deserializer = strategy, string = if (isUnit) EMPTY_OBJECT else text)
}

/** [text] parsed as a JSON object or array; anything else, even text the parser lets through, is unreadable. */
internal fun parseJsonStructure(text: String): JsonElement {
    val element = ApiJson.parseToJsonElement(text)
    if (element !is JsonObject && element !is JsonArray) throw SerializationException("Not a JSON object or array")
    return element
}
