package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.ActivityPub
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.NotificationEntity
import zone.thewired.droid.protocol.activitypub.mapping.toNotification
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ActivityPubNotificationsTest {
    private val account = AccountKey(ActivityPub.ID, ServerAddress("example.social"), "1")
    private val requests = mutableListOf<HttpRequestData>()
    private val missing = MockServer.MockAnswer(body = "", status = HttpStatusCode.NotFound)
    private val broken = MockServer.MockAnswer(body = "", status = HttpStatusCode.InternalServerError)
    private val serverError = Outcome.Failure(SessionError.Server(500, "Internal Server Error"))

    /** Notifications over a server that answers only the notifications path. */
    private fun notifications(
        status: HttpStatusCode = HttpStatusCode.OK,
        body: String = Fixtures.read("api/notifications.json"),
        link: String? = null,
    ): ActivityPubNotifications {
        val engine =
            MockEngine { request ->
                requests += request
                if (request.url.encodedPath == "/api/v1/notifications") {
                    respond(
                        content = body,
                        status = status,
                        headers = if (link == null) headersOf() else headersOf(HttpHeaders.Link, link),
                    )
                } else {
                    respond(content = "", status = HttpStatusCode.NotFound)
                }
            }
        val api =
            ApiClient(
                http = HttpClient(engine),
                server = account.server,
                token = "token",
                log =
                    LogSink {
                        _,
                        _,
                        _,
                        ->
                    },
            )
        return ActivityPubNotifications(api, account, Capabilities.NONE)
    }

    @Test
    fun `filters the plain list by kind`() =
        runTest {
            val outcome = notifications().notifications(null, setOf(NotificationType.Follow))
            val page = assertIs<Outcome.Success<Page<Notification>>>(outcome).value
            assertEquals(listOf("9004"), page.items.map { it.id })
            val url = requests.single().url
            assertEquals(listOf("follow"), url.parameters.getAll("types[]"))
        }

    @Test
    fun `fetches the first page from the notifications path`() =
        runTest {
            val expected =
                ApiJson
                    .decodeFromString<List<NotificationEntity>>(Fixtures.read("api/notifications.json"))
                    .map { it.toNotification("example.social") }
            val outcome = notifications().notifications(null)
            assertEquals(Outcome.Success(Page(expected, next = null, previous = null)), outcome)
            assertEquals(
                listOf(
                    NotificationType.Mention,
                    NotificationType.Boost,
                    NotificationType.Favourite,
                    NotificationType.Follow,
                    NotificationType.Reaction,
                ),
                expected.map { it.type },
            )
            val request = requests.single()
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("https://example.social/api/v1/notifications?limit=20", request.url.toString())
        }

    @Test
    fun `passes the cursor and returns the link cursors`() =
        runTest {
            val link =
                """<https://example.social/api/v1/notifications?max_id=5>; rel="next", """ +
                    """<https://example.social/api/v1/notifications?min_id=9>; rel="prev""""
            val outcome = notifications(body = "[]", link = link).notifications(Cursor("max_id=100"))
            assertEquals(Outcome.Success(Page(emptyList(), Cursor("max_id=5"), Cursor("min_id=9"))), outcome)
            val url = requests.single().url.toString()
            assertEquals("https://example.social/api/v1/notifications?limit=20&max_id=100", url)
        }

    @Test
    fun `passes a server error through`() =
        runTest {
            val outcome = notifications(status = HttpStatusCode.InternalServerError, body = "").notifications(null)
            assertEquals(Outcome.Failure(SessionError.Server(500, "Internal Server Error")), outcome)
        }

    @Test
    fun `reads the unread count without asking for markers`() =
        runTest {
            val server = MockServer.MockApi(mapOf(UNREAD_COUNT_PATH to fixture("api/unread-count.json")))
            assertEquals(Outcome.Success(3), over(server).unreadCount())
            assertEquals(UNREAD_COUNT_PATH, server.path())
        }

    @Test
    fun `takes the count from the marker when the server has no unread count`() =
        runTest {
            val server =
                MockServer.MockApi(
                    mapOf(UNREAD_COUNT_PATH to missing, MARKERS_PATH to fixture("api/markers-pleroma.json")),
                )
            assertEquals(Outcome.Success(5), over(server).unreadCount())
            assertEquals(listOf(UNREAD_COUNT_PATH, MARKERS_PATH), server.requests.map { it.url.encodedPath })
            val request = server.requests.last()
            assertEquals("notifications", request.url.parameters["timeline[]"])
        }

    @Test
    fun `counts the notifications since the marker when it carries no count`() =
        runTest {
            val server =
                MockServer.MockApi(
                    mapOf(
                        UNREAD_COUNT_PATH to missing,
                        MARKERS_PATH to fixture("api/markers-mastodon.json"),
                        LIST_PATH to fixture("api/notifications.json"),
                    ),
                )
            assertEquals(Outcome.Success(5), over(server).unreadCount())
            val request = server.requests.last()
            assertEquals(LIST_PATH, request.url.encodedPath)
            assertEquals("35", request.url.parameters["since_id"])
            assertEquals("40", request.url.parameters["limit"])
        }

    @Test
    fun `counts nothing when the marker was never set`() =
        runTest {
            val server =
                MockServer.MockApi(
                    mapOf(UNREAD_COUNT_PATH to missing, MARKERS_PATH to MockServer.MockAnswer(body = "{}")),
                )
            assertEquals(Outcome.Success(0), over(server).unreadCount())
            assertEquals(2, server.requests.size)
        }

    @Test
    fun `passes an unread count server error through`() =
        runTest {
            val server = MockServer.MockApi(mapOf(UNREAD_COUNT_PATH to broken))
            assertEquals(serverError, over(server).unreadCount())
            assertEquals(UNREAD_COUNT_PATH, server.path())
        }

    @Test
    fun `passes a failing markers call through`() =
        runTest {
            val server = MockServer.MockApi(mapOf(UNREAD_COUNT_PATH to missing, MARKERS_PATH to broken))
            assertEquals(serverError, over(server).unreadCount())
        }

    @Test
    fun `takes the count from the marker when the unread count is a client error`() =
        runTest {
            val refused =
                MockServer.MockAnswer(
                    body = Fixtures.read("api/unread-count-error-pleroma.json"),
                    status = HttpStatusCode.BadRequest,
                )
            val server =
                MockServer.MockApi(
                    mapOf(UNREAD_COUNT_PATH to refused, MARKERS_PATH to fixture("api/markers-pleroma-live.json")),
                )
            assertEquals(Outcome.Success(0), over(server).unreadCount())
            assertEquals(listOf(UNREAD_COUNT_PATH, MARKERS_PATH), server.requests.map { it.url.encodedPath })
        }

    @Test
    fun `uses the marker's own count when nothing was ever read`() =
        runTest {
            val server =
                MockServer.MockApi(
                    mapOf(
                        UNREAD_COUNT_PATH to missing,
                        MARKERS_PATH to fixture("api/markers-pleroma-never-read.json"),
                    ),
                )
            assertEquals(Outcome.Success(4), over(server).unreadCount())
            assertEquals(listOf(UNREAD_COUNT_PATH, MARKERS_PATH), server.requests.map { it.url.encodedPath })
        }

    @Test
    fun `does not fall back on refused credentials or rate limits`() =
        runTest {
            val unauthorized = refusing(HttpStatusCode.Unauthorized)
            assertEquals(Outcome.Failure(SessionError.Unauthorized), over(unauthorized).unreadCount())
            assertEquals(UNREAD_COUNT_PATH, unauthorized.path())

            val limited = refusing(HttpStatusCode.TooManyRequests)
            assertEquals(Outcome.Failure(SessionError.RateLimited(null)), over(limited).unreadCount())
            assertEquals(UNREAD_COUNT_PATH, limited.path())

            val forbidden = refusing(HttpStatusCode.Forbidden)
            assertEquals(Outcome.Failure(SessionError.Forbidden), over(forbidden).unreadCount())
            assertEquals(UNREAD_COUNT_PATH, forbidden.path())
        }

    @Test
    fun `reads the read marker`() =
        runTest {
            val expected =
                mapOf(
                    "api/markers-pleroma-live.json" to "183",
                    "api/markers-mastodon.json" to "35",
                    "api/markers-wired.json" to null,
                )
            expected.forEach { (path, lastReadId) ->
                val server = MockServer.MockApi(mapOf(MARKERS_PATH to fixture(path)))
                assertEquals(Outcome.Success(lastReadId), over(server).readMarker())
                assertEquals("notifications", server.parameters()["timeline[]"])
                assertEquals(MARKERS_PATH, server.path())
            }
        }

    @Test
    fun `passes a failing marker read through`() =
        runTest {
            val server = MockServer.MockApi(mapOf(MARKERS_PATH to broken))
            assertEquals(serverError, over(server).readMarker())
        }

    @Test
    fun `marks notifications read by posting the marker`() =
        runTest {
            val server = MockServer.MockApi(mapOf(MARKERS_PATH to MockServer.MockAnswer(body = "{}")))
            assertEquals(Outcome.Success(Unit), over(server).markRead("9"))
            val request = server.requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals(MARKERS_PATH, request.url.encodedPath)
            assertEquals("notifications%5Blast_read_id%5D=9", request.body.toByteArray().decodeToString())
        }

    @Test
    fun `passes a failing mark through`() =
        runTest {
            val server = MockServer.MockApi(mapOf(MARKERS_PATH to broken))
            assertEquals(serverError, over(server).markRead("9"))
        }

    /** Notifications over [server]. */
    private fun over(server: MockServer.MockApi) =
        ActivityPubNotifications(server.client, server.account, Capabilities.NONE)

    /** A server that answers the count and the markers with an empty body and [status]. */
    private fun refusing(status: HttpStatusCode): MockServer.MockApi {
        val answer = MockServer.MockAnswer(body = "", status = status)
        return MockServer.MockApi(mapOf(UNREAD_COUNT_PATH to answer, MARKERS_PATH to answer))
    }

    /** A successful answer holding the fixture at [path]. */
    private fun fixture(path: String) = MockServer.MockAnswer(body = Fixtures.read(path))

    private companion object {
        const val LIST_PATH = "/api/v1/notifications"
        const val UNREAD_COUNT_PATH = "/api/v1/notifications/unread_count"
        const val MARKERS_PATH = "/api/v1/markers"
    }
}
