package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.model.ServerAddress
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

class ActivityPubNotificationsTest {
    private val account = AccountKey(ActivityPub.ID, ServerAddress("example.social"), "1")
    private val requests = mutableListOf<HttpRequestData>()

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
        return ActivityPubNotifications(api, account)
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
            assertEquals("https://example.social/api/v1/notifications?limit=30", request.url.toString())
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
            assertEquals("https://example.social/api/v1/notifications?limit=30&max_id=100", url)
        }

    @Test
    fun `passes a server error through`() =
        runTest {
            val outcome = notifications(status = HttpStatusCode.InternalServerError, body = "").notifications(null)
            assertEquals(Outcome.Failure(SessionError.Server(500, "Internal Server Error")), outcome)
        }
}
