package zone.thewired.droid.protocol.activitypub.api

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.session.Outcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** What [ApiClient] logs about why a request failed. */
class ApiClientFailureLogTest {
    private val lines = mutableListOf<String>()

    /** Posts to a server that answers [status] with [body], and returns the warning that was logged. */
    private suspend fun warningFor(
        status: HttpStatusCode,
        body: String = "",
    ): String {
        val client =
            ApiClient(
                http = HttpClient(MockEngine { respond(content = body, status = status) }),
                server = ServerAddress("example.social"),
                token = "token",
                log = LogSink { _, tag, line -> lines += "$tag: $line" },
            )
        assertIs<Outcome.Failure>(client.post<JsonElement>(PATH))
        return lines.last()
    }

    @Test
    fun `a refusal is logged with its status and the server's message`() =
        runTest {
            val warning =
                warningFor(
                    status = HttpStatusCode.UnprocessableEntity,
                    body = """{"error":"The status is over the character limit"}""",
                )
            assertEquals("api: POST $PATH failed: Server 422 The status is over the character limit", warning)
        }

    @Test
    fun `a server error without a body is logged with the status description`() =
        runTest {
            val warning = warningFor(HttpStatusCode.InternalServerError)
            assertEquals("api: POST $PATH failed: Server 500 Internal Server Error", warning)
        }

    @Test
    fun `other failures are logged with their kind only`() =
        runTest {
            val warning = warningFor(status = HttpStatusCode.NotFound, body = """{"error":"secret detail"}""")
            assertEquals("api: POST $PATH failed: NotFound", warning)
        }

    private companion object {
        const val PATH = "/api/v1/statuses"
    }
}
