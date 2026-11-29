package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PushNotice
import zone.thewired.droid.core.protocol.session.PushSubscription
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.protocol.activitypub.ActivityPub
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class ActivityPubPushTest {
    private val requests = mutableListOf<HttpRequestData>()
    private val subscription =
        PushSubscription(endpoint = "https://push.test/up/1", publicKey = "pk", authSecret = "as")

    private fun push(
        status: HttpStatusCode = HttpStatusCode.OK,
        body: String = "{}",
        isOffline: Boolean = false,
    ): ActivityPubPush {
        val engine =
            MockEngine { request ->
                requests += request
                if (isOffline) throw IOException("offline")
                respond(content = body, status = status)
            }
        val account = AccountKey(ActivityPub.ID, ServerAddress("example.social"), "1")
        val api =
            ApiClient(
                http = HttpClient(engine),
                server = account.server,
                token = "token",
                log = LogSink { _, _, _ -> },
            )
        return ActivityPubPush(api = api, account = account)
    }

    @Test
    fun `subscribe posts the exact subscription json`() =
        runTest {
            assertEquals(Outcome.Success(Unit), push().subscribe(subscription))
            val request = requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("https://example.social/api/v1/push/subscription", request.url.toString())
            val sent = assertIs<TextContent>(request.body)
            assertEquals(ContentType.Application.Json, sent.contentType.withoutParameters())
            val expected =
                """{"subscription":{"endpoint":"https://push.test/up/1","keys":{"p256dh":"pk","auth":"as"}},""" +
                    """"data":{"alerts":{"mention":true,"status":true,"reblog":true,"follow":true,""" +
                    """"follow_request":true,"favourite":true,"poll":true,"update":true,""" +
                    """"pleroma:emoji_reaction":true,"pleroma:chat_mention":true},"policy":"all"}}"""
            assertEquals(expected, sent.text)
        }

    @Test
    fun `subscribe passes a 422 through as a server error`() =
        runTest {
            val outcome =
                push(status = HttpStatusCode.UnprocessableEntity, body = """{"error":"Validation failed"}""")
                    .subscribe(subscription)
            assertEquals(Outcome.Failure(SessionError.Server(422, "Validation failed")), outcome)
        }

    @Test
    fun `unsubscribe deletes the subscription`() =
        runTest {
            assertEquals(Outcome.Success(Unit), push().unsubscribe())
            val request = requests.single()
            assertEquals(HttpMethod.Delete, request.method)
            assertEquals("https://example.social/api/v1/push/subscription", request.url.toString())
        }

    @Test
    fun `unsubscribe counts a 404 as success`() =
        runTest {
            assertEquals(Outcome.Success(Unit), push(status = HttpStatusCode.NotFound).unsubscribe())
        }

    @Test
    fun `unsubscribe passes other failures through`() =
        runTest {
            assertEquals(
                Outcome.Failure(SessionError.Unauthorized),
                push(status = HttpStatusCode.Unauthorized).unsubscribe(),
            )
            assertIs<SessionError.Network>(assertIs<Outcome.Failure>(push(isOffline = true).unsubscribe()).error)
        }

    @Test
    fun `decode reads a full payload with a numeric notification id`() {
        val payload =
            """{"access_token":"secret","preferred_locale":"en","notification_id":42,""" +
                """"notification_type":"mention","icon":"https://x/i.png","title":"New mention","body":"hi"}"""
        assertEquals(
            PushNotice(notificationId = "42", type = "mention", title = "New mention", body = "hi"),
            push().decode(payload),
        )
    }

    @Test
    fun `decode reads a string notification id`() {
        val payload = """{"notification_id":"abc","notification_type":"follow","title":"t","body":"b"}"""
        assertEquals(
            PushNotice(notificationId = "abc", type = "follow", title = "t", body = "b"),
            push().decode(payload),
        )
    }

    @Test
    fun `decode reads a payload without a type or an id`() {
        assertEquals(
            PushNotice(notificationId = null, type = null, title = "t", body = "b"),
            push().decode("""{"title":"t","body":"b"}"""),
        )
        assertEquals(
            PushNotice(notificationId = null, type = null, title = "t", body = ""),
            push().decode("""{"notification_id":null,"title":"t"}"""),
        )
        assertEquals(
            PushNotice(notificationId = null, type = null, title = "", body = "b"),
            push().decode("""{"notification_id":{},"body":"b"}"""),
        )
    }

    @Test
    fun `decode answers null without a title and a body`() {
        assertNull(push().decode("""{"notification_id":1,"notification_type":"mention"}"""))
    }

    @Test
    fun `decode answers null for text that is not a push payload`() {
        assertNull(push().decode("not json"))
        assertNull(push().decode("[]"))
    }
}
