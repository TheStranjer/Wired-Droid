package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.headersOf
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.protocol.activitypub.ActivityPub
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** A mock server for session tests; holds the helpers, since only test classes may be top-level. */
internal object MockServer {
    /** What a [MockApi] answers for one path. */
    data class MockAnswer(
        val body: String,
        val status: HttpStatusCode = HttpStatusCode.OK,
        val link: String? = null,
    )

    /** A server that answers by encoded path and records every request it gets. */
    class MockApi(
        private val answers: Map<String, MockAnswer>,
        inTurn: List<MockAnswer> = emptyList(),
    ) {
        /** Every request received, oldest first. */
        val requests = mutableListOf<HttpRequestData>()

        /** The answers still to give, one per request whatever its path, before [answers] apply. */
        private val queued = ArrayDeque(inTurn)

        /** The account the session under test belongs to. */
        val account = AccountKey(ActivityPub.ID, ServerAddress("example.social"), "1")

        /** The client wired to the mock server. */
        val client: ApiClient =
            ApiClient(
                http = HttpClient(MockEngine { request -> answer(request) }),
                server = account.server,
                token = "token",
                log = LogSink { _, _, _ -> },
            )

        private fun MockRequestHandleScope.answer(request: HttpRequestData): HttpResponseData {
            requests += request
            val found =
                queued.removeFirstOrNull()
                    ?: answers[request.url.encodedPath]
                    ?: MockAnswer(body = "", status = HttpStatusCode.NotImplemented)
            val headers = found.link?.let { headersOf(HttpHeaders.Link, it) } ?: headersOf()
            return respond(content = found.body, status = found.status, headers = headers)
        }

        /** The query parameters of the only request received. */
        fun parameters(): Parameters = requests.single().url.parameters

        /** The encoded path of the only request received. */
        fun path(): String = requests.single().url.encodedPath
    }
}
