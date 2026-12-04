package zone.thewired.droid.protocol.activitypub.streaming

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.server.application.install
import io.ktor.server.request.uri
import io.ktor.server.routing.routing
import io.ktor.server.testing.TestApplication
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.ActivityPub
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.session.ActivityPubStreaming
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import io.ktor.server.websocket.WebSockets as ServerWebSockets

/** The path of the instance document that names the streaming origin. */
private const val INSTANCE_PATH = "/api/v2/instance"

@OptIn(ExperimentalCoroutinesApi::class)
class ActivityPubStreamingTest {
    private val token = "secret-token-123"
    private val account = AccountKey(ActivityPub.ID, ServerAddress("localhost"), "1")

    /** What a scripted server saw: how many connections it took, and each one's subprotocol header and URI. */
    private class Seen {
        val connections = AtomicInteger()
        val requests = CopyOnWriteArrayList<Pair<String?, String>>()
    }

    private fun deleted(id: String): String = """{"stream":["user"],"event":"delete","payload":"$id"}"""

    private fun postDeleted(id: String): StreamEvent = StreamEvent.PostDeleted(id)

    private fun streaming(
        http: HttpClient,
        account: AccountKey = this.account,
        scheme: String = "ws",
        capabilities: Capabilities = Capabilities(setOf(Capability.Streaming)),
        log: LogSink = LogSink { _, _, _ -> },
    ): ActivityPubStreaming =
        ActivityPubStreaming(
            api = ApiClient(http = http, server = account.server, token = token, log = log),
            account = account,
            capabilities = capabilities,
            http = http,
            token = token,
            scheme = scheme,
        )

    /** Answers a request for the instance document as a server without one does. */
    private fun MockRequestHandleScope.noInstance(): HttpResponseData =
        respond(content = "", status = HttpStatusCode.NotFound)

    /**
     * A client whose server answers the instance request with [document] and refuses every other request,
     * recording the URL and subprotocol of each of those in [requests].
     */
    private fun naming(
        document: String,
        requests: MutableList<Pair<Url, String?>>,
    ): HttpClient =
        HttpClient(
            MockEngine { request ->
                if (request.url.encodedPath == INSTANCE_PATH) {
                    respond(content = document, status = HttpStatusCode.OK)
                } else {
                    requests += request.url to request.headers[HttpHeaders.SecWebSocketProtocol]
                    respond(content = "", status = HttpStatusCode.Unauthorized)
                }
            },
        ) { install(WebSockets) }

    /** The URL a `wss` stream of [account] connects to when the instance document is [document]. */
    private suspend fun connectedUrl(
        document: String,
        account: AccountKey = this.account,
    ): Url {
        val requests = mutableListOf<Pair<Url, String?>>()
        val http = naming(document, requests)
        streaming(http, account, scheme = "wss").events().toList()
        http.close()
        return requests.single().first
    }

    /** A server that sends connection number `n` the frames of `script(n)` and then closes it. */
    private fun scripted(
        seen: Seen,
        script: (Int) -> List<String>,
    ): TestApplication =
        TestApplication {
            application {
                install(ServerWebSockets)
                routing {
                    webSocket("/api/v1/streaming") {
                        seen.requests += call.request.headers[HttpHeaders.SecWebSocketProtocol] to call.request.uri
                        script(seen.connections.getAndIncrement()).forEach { send(Frame.Text(it)) }
                        close()
                    }
                }
            }
        }

    /** Runs [block] with a stream that talks to this application over `ws://`. */
    private suspend fun TestApplication.streamOnce(block: suspend (ActivityPubStreaming) -> Unit) {
        start()
        val http = createClient { install(WebSockets) }
        try {
            block(streaming(http))
        } finally {
            http.close()
            withContext(NonCancellable) { stop() }
        }
    }

    /** A client whose engine answers every connection attempt with [answer], counting the attempts. */
    private fun answering(
        attempts: AtomicInteger,
        urls: MutableList<String> = mutableListOf(),
        answer: () -> HttpStatusCode,
    ): HttpClient =
        HttpClient(
            MockEngine { request ->
                if (request.url.encodedPath == INSTANCE_PATH) {
                    noInstance()
                } else {
                    attempts.incrementAndGet()
                    urls += request.url.toString() + " " + request.headers[HttpHeaders.SecWebSocketProtocol].orEmpty()
                    respond(content = "", status = answer())
                }
            },
        ) { install(WebSockets) }

    @Test
    fun `emits the events of a connection and sends the token only as the subprotocol`() =
        runTest {
            val seen = Seen()
            scripted(seen) { listOf(deleted("1"), deleted("2")) }.streamOnce { streaming ->
                assertEquals(listOf(postDeleted("1"), postDeleted("2")), streaming.events().take(2).toList())
            }
            val expected = listOf<Pair<String?, String>>(token to "/api/v1/streaming?stream=user")
            assertEquals(expected, seen.requests.toList())
        }

    @Test
    fun `frames that do not parse are skipped`() =
        runTest {
            val frames = listOf("garbage", """{"event":"nope","payload":"1"}""", deleted("5"))
            scripted(Seen()) { frames }.streamOnce { streaming ->
                assertEquals(postDeleted("5"), streaming.events().first())
            }
        }

    @Test
    fun `a closed connection is opened again after one second`() =
        runTest {
            val seen = Seen()
            val server =
                scripted(seen) { n ->
                    if (n ==
                        0
                    ) {
                        listOf(deleted("1"), deleted("2"))
                    } else {
                        listOf(deleted("3"))
                    }
                }
            server.streamOnce { streaming ->
                val events =
                    streaming
                        .events()
                        .filterIsInstance<StreamEvent.PostDeleted>()
                        .take(3)
                        .toList()
                assertEquals(listOf(postDeleted("1"), postDeleted("2"), postDeleted("3")), events)
            }
            assertEquals(1_000L, testScheduler.currentTime)
            assertEquals(2, seen.connections.get())
        }

    @Test
    fun `reports each reconnection between the frames`() =
        runTest {
            val server = scripted(Seen()) { n -> listOf(deleted("${n + 1}")) }
            server.streamOnce { streaming ->
                val expected = listOf(postDeleted("1"), StreamEvent.Reconnected, postDeleted("2"))
                assertEquals(expected, streaming.events().take(3).toList())
            }
        }

    @Test
    fun `reports no reconnection for the first connection`() =
        runTest {
            scripted(Seen()) { listOf(deleted("1")) }.streamOnce { streaming ->
                assertEquals(postDeleted("1"), streaming.events().first())
            }
        }

    @Test
    fun `the wait doubles while connections deliver nothing`() =
        runTest {
            val seen = Seen()
            scripted(seen) { n -> if (n == 3) listOf(deleted("1")) else emptyList() }.streamOnce { streaming ->
                assertEquals(postDeleted("1"), streaming.events().filterIsInstance<StreamEvent.PostDeleted>().first())
            }
            assertEquals(7_000L, testScheduler.currentTime)
            assertEquals(4, seen.connections.get())
        }

    @Test
    fun `the wait stops growing at sixty seconds`() =
        runTest {
            scripted(Seen()) { n -> if (n == 8) listOf(deleted("1")) else emptyList() }.streamOnce { streaming ->
                assertEquals(postDeleted("1"), streaming.events().filterIsInstance<StreamEvent.PostDeleted>().first())
            }
            assertEquals(183_000L, testScheduler.currentTime)
        }

    @Test
    fun `a connection that delivered a frame resets the wait to one second`() =
        runTest {
            scripted(Seen()) { n -> if (n >= 2) listOf(deleted("$n")) else emptyList() }.streamOnce { streaming ->
                val posts = streaming.events().filterIsInstance<StreamEvent.PostDeleted>()
                assertEquals(listOf(postDeleted("2"), postDeleted("3")), posts.take(2).toList())
            }
            assertEquals(4_000L, testScheduler.currentTime)
        }

    @Test
    fun `an unauthorized handshake completes the flow without retrying`() =
        runTest {
            val attempts = AtomicInteger()
            val http = answering(attempts) { HttpStatusCode.Unauthorized }
            assertEquals(emptyList<StreamEvent>(), streaming(http).events().toList())
            assertEquals(1, attempts.get())
            assertEquals(0L, testScheduler.currentTime)
            http.close()
        }

    @Test
    fun `a forbidden handshake completes the flow without retrying`() =
        runTest {
            val attempts = AtomicInteger()
            val http = answering(attempts) { HttpStatusCode.Forbidden }
            assertEquals(emptyList<StreamEvent>(), streaming(http).events().toList())
            assertEquals(1, attempts.get())
            http.close()
        }

    @Test
    fun `network failures are retried and a later rejection ends the flow`() =
        runTest {
            val attempts = AtomicInteger()
            val engine =
                MockEngine { request ->
                    if (request.url.encodedPath == INSTANCE_PATH) {
                        noInstance()
                    } else {
                        if (attempts.getAndIncrement() < 3) throw IOException("network is down")
                        respond(content = "", status = HttpStatusCode.Unauthorized)
                    }
                }
            val http = HttpClient(engine) { install(WebSockets) }
            assertEquals(emptyList<StreamEvent>(), streaming(http).events().toList())
            assertEquals(4, attempts.get())
            assertEquals(7_000L, testScheduler.currentTime)
            http.close()
        }

    @Test
    fun `a refusal that is not a rejection is retried`() =
        runTest {
            val attempts = AtomicInteger()
            val http =
                answering(attempts) {
                    if (attempts.get() < 3) HttpStatusCode.BadGateway else HttpStatusCode.Forbidden
                }
            assertEquals(emptyList<StreamEvent>(), streaming(http).events().toList())
            assertEquals(3, attempts.get())
            assertEquals(3_000L, testScheduler.currentTime)
            http.close()
        }

    @Test
    fun `the url holds the host and port, the scheme defaults to wss and the token stays in the header`() =
        runTest {
            val urls = mutableListOf<String>()
            val http = answering(AtomicInteger(), urls) { HttpStatusCode.Forbidden }
            val remote = account.copy(server = ServerAddress("example.social", 8443))
            streaming(http, remote, scheme = "wss").events().toList()
            val api = ApiClient(http = http, server = account.server, token = token, log = LogSink { _, _, _ -> })
            val capabilities = Capabilities(setOf(Capability.Streaming))
            ActivityPubStreaming(api = api, account = account, capabilities = capabilities, http = http, token = token)
                .events()
                .toList()
            val (remoteUrl, remoteToken) = urls[0].split(' ')
            val (localUrl, localToken) = urls[1].split(' ')
            assertEquals(2, urls.size)
            assertEquals(listOf(token, token), listOf(remoteToken, localToken))
            val parsedRemote = Url(remoteUrl)
            assertEquals("wss", parsedRemote.protocol.name)
            assertEquals("example.social", parsedRemote.host)
            assertEquals(8443, parsedRemote.port)
            assertEquals("/api/v1/streaming", parsedRemote.encodedPath)
            assertEquals("stream=user", parsedRemote.encodedQuery)
            val local = Url(localUrl)
            assertEquals("wss", local.protocol.name)
            assertEquals("localhost", local.host)
            assertEquals("/api/v1/streaming", local.encodedPath)
            assertEquals("stream=user", local.encodedQuery)
            assertTrue(listOf(remoteUrl, localUrl).none { token in it })
            http.close()
        }

    @Test
    fun `opens no connection without the streaming capability`() =
        runTest {
            val engine = MockEngine { respond(content = "", status = HttpStatusCode.Unauthorized) }
            val http = HttpClient(engine) { install(WebSockets) }
            val streaming = streaming(http, capabilities = Capabilities.NONE)
            assertEquals(emptyList<StreamEvent>(), streaming.events().toList())
            assertTrue(engine.requestHistory.isEmpty())
            http.close()
        }

    @Test
    fun `connects to the streaming origin the server names`() =
        runTest {
            val requests = mutableListOf<Pair<Url, String?>>()
            val http = naming(Fixtures.read("instance/mastodon-v2.json"), requests)
            streaming(http, scheme = "wss").events().toList()
            val (url, subprotocol) = requests.single()
            assertEquals("wss", url.protocol.name)
            assertEquals("streaming.mastodon.test", url.host)
            assertEquals("/api/v1/streaming", url.encodedPath)
            assertEquals("stream=user", url.encodedQuery)
            assertEquals(token, subprotocol)
            assertTrue(token !in url.toString())
            http.close()
        }

    @Test
    fun `every server family names a streaming origin the same way`() =
        runTest {
            assertEquals("pleroma.test", connectedUrl(Fixtures.read("instance/pleroma-v2.json")).host)
        }

    @Test
    fun `falls back to the account host when the named origin uses another scheme`() =
        runTest {
            val document = """{"configuration":{"urls":{"streaming":"https://elsewhere.test"}}}"""
            assertEquals("localhost", connectedUrl(document).host)
        }

    @Test
    fun `falls back to the account host when the named origin has no host`() =
        runTest {
            val document = """{"configuration":{"urls":{"streaming":"wss://"}}}"""
            val remote = account.copy(server = ServerAddress("example.social"))
            assertEquals("example.social", connectedUrl(document, remote).host)
        }

    @Test
    fun `falls back to the account host when the instance names no origin`() =
        runTest {
            assertEquals("localhost", connectedUrl("""{"configuration":{}}""").host)
        }

    @Test
    fun `logs where it connects but never the token`() =
        runTest {
            val lines = mutableListOf<String>()
            val http = naming(Fixtures.read("instance/mastodon-v2.json"), mutableListOf())
            streaming(http, scheme = "wss", log = { _, _, message -> lines += message }).events().toList()
            assertTrue("connecting to streaming.mastodon.test" in lines)
            assertTrue(lines.none { token in it })
            http.close()
        }

    @Test
    fun `the wait is 1, 2, 4 and so on, and never more than sixty seconds`() {
        assertEquals(
            listOf(1, 2, 4, 8, 16, 32, 60, 60, 60, 60).map { it.seconds },
            (0..9).map { reconnectDelay(it) },
        )
        assertEquals(60.seconds, reconnectDelay(Int.MAX_VALUE))
    }
}
