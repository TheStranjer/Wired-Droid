package zone.thewired.droid.protocol.activitypub.oauth

import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.forms.submitForm
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.isSuccess
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.protocol.activitypub.api.ApiJson

/** The longest part of an error answer kept in a [SessionError.Server] message. */
private const val MAX_MESSAGE_LENGTH = 200

/** The status reported for an answer that arrived with 2xx but could not be read. */
internal const val STATUS_OK: Int = 200

/** The message of a failure for an answer that could not be read. */
internal const val UNREADABLE_ANSWER: String = "unreadable answer"

/** Sends the request and returns the body of a 2xx answer, or the matching failure; never throws on I/O errors. */
internal suspend fun callApi(request: suspend () -> HttpResponse): Outcome<String> =
    try {
        val response = request()
        val text = response.bodyAsText()
        val status = response.status
        when {
            status.isSuccess() -> {
                Outcome.Success(text)
            }

            status == HttpStatusCode.Unauthorized -> {
                Outcome.Failure(SessionError.Unauthorized)
            }

            status == HttpStatusCode.Forbidden -> {
                Outcome.Failure(SessionError.Forbidden)
            }

            else -> {
                Outcome.Failure(SessionError.Server(status = status.value, message = text.take(n = MAX_MESSAGE_LENGTH)))
            }
        }
    } catch (e: IOException) {
        Outcome.Failure(SessionError.Network(detail = e.message.orEmpty()))
    }

/** This body decoded as a [T], or a failure for an answer that is not one. */
internal inline fun <reified T> Outcome<String>.decoded(): Outcome<T> =
    when (this) {
        is Outcome.Failure -> {
            this
        }

        is Outcome.Success -> {
            try {
                Outcome.Success(ApiJson.decodeFromString<T>(value))
            } catch (ignored: SerializationException) {
                Outcome.Failure(SessionError.Server(status = STATUS_OK, message = UNREADABLE_ANSWER))
            }
        }
    }

/** This outcome's value passed to [next], which makes the outcome of the following step; a failure stops here. */
internal suspend inline fun <T, R> Outcome<T>.andThen(next: suspend (T) -> Outcome<R>): Outcome<R> =
    when (this) {
        is Outcome.Success -> next(value)
        is Outcome.Failure -> this
    }

/** Posts [values] to [url] as a form, asking for JSON, and returns the body of a 2xx answer or the matching failure. */
internal suspend fun postForm(
    http: HttpClient,
    url: String,
    values: Map<String, String>,
): Outcome<String> {
    val form = Parameters.build { values.forEach { (name, value) -> append(name = name, value = value) } }
    return callApi { http.submitForm(url = url, formParameters = form) { accept(ContentType.Application.Json) } }
}
