package zone.thewired.droid.protocol.activitypub.api

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.JsonElement
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Which answers [ApiClient] reports as refusing the token. */
class ApiClientUnauthorizedTest {
    private var reports = 0

    private fun apiClient(handler: MockRequestHandler): ApiClient =
        ApiClient(
            http = HttpClient(MockEngine(handler)),
            server = ServerAddress("example.social"),
            token = "token",
            log = LogSink { _, _, _ -> },
            onUnauthorized = { reports++ },
        )

    private fun answering(status: HttpStatusCode): ApiClient = apiClient { respond(content = "", status = status) }

    @Test
    fun `a 401 answer is reported once`() =
        runTest {
            val outcome = answering(HttpStatusCode.Unauthorized).get<JsonElement>(PATH)
            assertEquals(Outcome.Failure(SessionError.Unauthorized), outcome)
            assertEquals(1, reports)
        }

    @Test
    fun `other failures are not reported`() =
        runTest {
            val statuses =
                listOf(HttpStatusCode.Forbidden, HttpStatusCode.NotFound, HttpStatusCode.InternalServerError)
            for (status in statuses) {
                assertIs<Outcome.Failure>(answering(status).get<JsonElement>(PATH))
            }
            val unreachable = apiClient { throw IOException("connection refused") }
            assertIs<Outcome.Failure>(unreachable.get<JsonElement>(PATH))
            assertEquals(0, reports)
        }

    private companion object {
        const val PATH = "/api/v1/timelines/home"
    }
}
