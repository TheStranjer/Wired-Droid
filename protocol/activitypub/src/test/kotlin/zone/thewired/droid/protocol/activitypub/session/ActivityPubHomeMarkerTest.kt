package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.forms.FormDataContent
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Marker
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals

class ActivityPubHomeMarkerTest {
    private val capable = Capabilities(setOf(Capability.HomeMarker))
    private val unsupported = Outcome.Failure(SessionError.Unsupported(capability = Capability.HomeMarker))

    private fun server(answer: MockAnswer): MockApi = MockApi(mapOf(MARKERS_PATH to answer))

    private fun fixture(name: String): MockAnswer = MockAnswer(body = Fixtures.read("api/$name.json"))

    private fun marker(
        mock: MockApi,
        capabilities: Capabilities = capable,
    ): ActivityPubHomeMarker = ActivityPubHomeMarker(mock.client, capabilities)

    @Test
    fun `reads the marker of each server that keeps one`() =
        runTest {
            val mastodon = server(fixture("markers-home-mastodon"))
            assertEquals(
                Outcome.Success(Marker(lastReadId = "113560000000000001", version = 7)),
                marker(mastodon).read(),
            )
            assertEquals("home", mastodon.parameters()["timeline[]"])
            assertEquals(
                Outcome.Success(Marker(lastReadId = "113560000000000009", version = 4)),
                marker(server(fixture("markers-home-wired"))).read(),
            )
        }

    @Test
    fun `reads no marker when it was never set`() =
        runTest {
            assertEquals(Outcome.Success(null), marker(server(fixture("markers-wired"))).read())
            val empty = server(MockAnswer(body = """{"home":{"last_read_id":null,"version":0}}"""))
            assertEquals(Outcome.Success(null), marker(empty).read())
        }

    @Test
    fun `writes the entry id as a form`() =
        runTest {
            val mock = server(fixture("markers-home-mastodon"))
            val written = Marker(lastReadId = "113560000000000001", version = 7)
            assertEquals(Outcome.Success(written), marker(mock).save("42"))
            val request = mock.requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals(listOf("42"), (request.body as FormDataContent).formData.getAll("home[last_read_id]"))
        }

    /** A marker over a server that answers each request with the next of [statuses], recording it in [requests]. */
    private fun answering(
        requests: MutableList<HttpRequestData>,
        vararg statuses: HttpStatusCode,
    ): ActivityPubHomeMarker {
        val engine =
            MockEngine { request ->
                requests += request
                respond(content = "{}", status = statuses[requests.size - 1])
            }
        val api =
            ApiClient(
                http = HttpClient(engine),
                server = MockApi(emptyMap()).account.server,
                token = "token",
                log = LogSink { _, _, _ -> },
            )
        return ActivityPubHomeMarker(api, capable)
    }

    @Test
    fun `sends a write that crossed another once more`() =
        runTest {
            val requests = mutableListOf<HttpRequestData>()
            val marker = answering(requests, HttpStatusCode.Conflict, HttpStatusCode.OK)
            assertEquals(Outcome.Success(null), marker.save("42"))
            assertEquals(2, requests.size)
        }

    @Test
    fun `gives up after a second conflict`() =
        runTest {
            val requests = mutableListOf<HttpRequestData>()
            val marker = answering(requests, HttpStatusCode.Conflict, HttpStatusCode.Conflict)
            assertEquals(Outcome.Failure(SessionError.Server(status = 409, message = "Conflict")), marker.save("42"))
            assertEquals(2, requests.size)
        }

    @Test
    fun `asks nothing without the capability`() =
        runTest {
            val mock = server(fixture("markers-home-mastodon"))
            val without = marker(mock, Capabilities.NONE)
            assertEquals(unsupported, without.read())
            assertEquals(unsupported, without.save("1"))
            assertEquals(0, mock.requests.size)
        }

    @Test
    fun `a missing endpoint counts as unsupported from then on`() =
        runTest {
            listOf(HttpStatusCode.NotFound, HttpStatusCode.NotImplemented).forEach { status ->
                val mock = server(MockAnswer(body = "", status = status))
                val marker = marker(mock)
                assertEquals(unsupported, marker.read())
                assertEquals(unsupported, marker.save("1"))
                assertEquals(1, mock.requests.size)
            }
        }

    @Test
    fun `passes other failures through and keeps asking`() =
        runTest {
            val mock = server(MockAnswer(body = "", status = HttpStatusCode.InternalServerError))
            val marker = marker(mock)
            val failure = Outcome.Failure(SessionError.Server(status = 500, message = "Internal Server Error"))
            assertEquals(failure, marker.read())
            assertEquals(failure, marker.save("1"))
            assertEquals(2, mock.requests.size)
        }
}
