package zone.thewired.droid.protocol.activitypub.api

import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import zone.thewired.droid.core.protocol.session.SessionError

/** The message of a failure for a 2xx answer that could not be read. */
private const val UNREADABLE_ANSWER = "unreadable answer"

/** The longest part of a server's error message that is kept. */
private const val MAX_MESSAGE_LENGTH = 200

/** The failure for a 2xx answer with the status [status] whose body could not be read. */
internal fun unreadableAnswer(status: Int): SessionError =
    SessionError.Server(status = status, message = UNREADABLE_ANSWER)

/** The failure the non-2xx answer [response] stands for; reads the body only when the status has no meaning. */
internal suspend fun failureOf(response: HttpResponse): SessionError =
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
            SessionError.RateLimited(retryAfterSeconds = response.headers[HttpHeaders.RetryAfter]?.toLongOrNull())
        }

        else -> {
            SessionError.Server(
                status = status.value,
                message =
                    errorMessage(response.bodyAsText()) ?: status.description,
            )
        }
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
