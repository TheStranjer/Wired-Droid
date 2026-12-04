package zone.thewired.droid.protocol.activitypub.api

import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.math.ceil
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import kotlin.time.Instant

/** The message of a failure for a 2xx answer that could not be read. */
private const val UNREADABLE_ANSWER = "unreadable answer"

/** The longest part of a server's error message that is kept. */
private const val MAX_MESSAGE_LENGTH = 200

/** The `X-RateLimit-Reset` header, which some servers send instead of `Retry-After`. */
private const val RATE_LIMIT_RESET = "X-RateLimit-Reset"

/** A reset number at or above this is a Unix time in seconds; below it, seconds from now. */
private const val UNIX_TIME_FLOOR = 1_000_000_000L

/** The failure for a 2xx answer with the status [status] whose body could not be read. */
internal fun unreadableAnswer(status: Int): SessionError =
    SessionError.Server(status = status, message = UNREADABLE_ANSWER)

/**
 * The failure the non-2xx answer [response] stands for; reads the body only when the status has no meaning.
 * A rate limit's reset time is measured from [now].
 */
internal suspend fun failureOf(
    response: HttpResponse,
    now: Instant,
): SessionError =
    when (val status = response.status) {
        HttpStatusCode.Unauthorized -> {
            SessionError.Unauthorized
        }

        HttpStatusCode.Forbidden -> {
            SessionError.Forbidden
        }

        HttpStatusCode.NotFound -> {
            SessionError.NotFound
        }

        HttpStatusCode.TooManyRequests -> {
            SessionError.RateLimited(retryAfterSeconds = waitSeconds(headers = response.headers, now = now))
        }

        else -> {
            SessionError.Server(
                status = status.value,
                message =
                    errorMessage(response.bodyAsText()) ?: status.description,
            )
        }
    }

/**
 * How many seconds [headers] ask to wait before trying again: `Retry-After` in seconds, else `X-RateLimit-Reset`
 * as seconds from now, a Unix time or an ISO-8601 instant, measured from [now]. Null when neither says.
 */
private fun waitSeconds(
    headers: Headers,
    now: Instant,
): Long? =
    headers[HttpHeaders.RetryAfter]?.trim()?.toLongOrNull()?.coerceAtLeast(0)
        ?: headers[RATE_LIMIT_RESET]?.let { resetWait(value = it.trim(), now = now) }

/** The seconds from [now] until the reset time [value], never below zero; null when [value] is unreadable. */
private fun resetWait(
    value: String,
    now: Instant,
): Long? {
    val number = value.toLongOrNull()
    val until =
        when {
            number == null -> parseInstant(value)?.let { it - now }
            number >= UNIX_TIME_FLOOR -> Instant.fromEpochSeconds(number) - now
            else -> number.seconds
        } ?: return null
    return ceil(until.toDouble(DurationUnit.SECONDS)).toLong().coerceAtLeast(0)
}

/** [value] read as an ISO-8601 instant, or null. */
private fun parseInstant(value: String): Instant? =
    try {
        Instant.parse(value)
    } catch (ignored: IllegalArgumentException) {
        null
    }

/** The `error` member of a JSON object body [text], or null when the body is not one or has none. */
private fun errorMessage(text: String): String? =
    try {
        ((ApiJson.parseToJsonElement(text) as? JsonObject)?.get("error") as? JsonPrimitive)
            ?.contentOrNull
            ?.takeIf { it.isNotBlank() }
            ?.take(MAX_MESSAGE_LENGTH)
    } catch (ignored: SerializationException) {
        null
    }
