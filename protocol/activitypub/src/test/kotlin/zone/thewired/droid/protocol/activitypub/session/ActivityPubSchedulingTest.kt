package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.fullPath
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostDraft
import zone.thewired.droid.core.protocol.session.ScheduledPost
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.ActivityPub
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

class ActivityPubSchedulingTest {
    private val account = AccountKey(ActivityPub.ID, ServerAddress("example.social"), "1")
    private val requests = mutableListOf<HttpRequestData>()
    private val mastodonJson = Fixtures.read("api/scheduled-status-mastodon.json")
    private val at = Instant.parse("2026-12-05T10:00:00Z")
    private val draft = PostDraft(text = "later", visibility = Visibility.Unlisted)

    private fun answering(
        body: String = mastodonJson,
        status: HttpStatusCode = HttpStatusCode.OK,
        capabilities: Capabilities = Capabilities(emptySet()),
    ): ActivityPubPublishing {
        val engine =
            MockEngine { request ->
                requests += request
                respond(content = body, status = status)
            }
        val http = HttpClient(engine)
        val api = ApiClient(http = http, server = account.server, token = "token", log = LogSink { _, _, _ -> })
        return ActivityPubPublishing(api = api, account = account, capabilities = capabilities)
    }

    @Test
    fun `a schedule sends the post with its time`() =
        runTest {
            assertIs<Outcome.Success<ScheduledPost>>(answering().schedule(draft, at))
            val request = requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/v1/statuses", request.url.fullPath)
            val sent = ApiJson.parseToJsonElement(assertIs<TextContent>(request.body).text) as JsonObject
            assertEquals(JsonPrimitive("later"), sent["status"])
            assertEquals(JsonPrimitive("unlisted"), sent["visibility"])
            assertEquals(JsonPrimitive("2026-12-05T10:00:00Z"), sent["scheduled_at"])
            assertTrue(!request.headers["Idempotency-Key"].isNullOrBlank())
        }

    @Test
    fun `each server family's schedule maps to the same shape`() =
        runTest {
            val expected = Outcome.Success(ScheduledPost(id = "3221", at = at))
            listOf(mastodonJson, Fixtures.read("api/scheduled-status-pleroma.json")).forEach { body ->
                assertEquals(expected, answering(body = body).schedule(draft, at))
            }
        }

    @Test
    fun `a time the server sends unreadable falls back to the one asked for`() =
        runTest {
            val body = mastodonJson.replace("2026-12-05T10:00:00.000Z", "soon")
            val asked = Instant.parse("2027-01-01T00:00:00Z")
            val outcome = answering(body = body).schedule(draft, asked)
            assertEquals(Outcome.Success(ScheduledPost(id = "3221", at = asked)), outcome)
        }

    @Test
    fun `an answer that is a post, not a schedule, is unreadable`() =
        runTest {
            val outcome = answering(body = Fixtures.read("api/status-plain.json")).schedule(draft, at)
            assertIs<SessionError.Server>(assertIs<Outcome.Failure>(outcome).error)
        }

    @Test
    fun `a time too soon reports the server's message`() =
        runTest {
            val message = "Scheduled time must be at least 5 minutes in the future"
            val publishing =
                answering(body = """{"error":"$message"}""", status = HttpStatusCode.UnprocessableEntity)
            val outcome = publishing.schedule(draft, at)
            assertEquals(Outcome.Failure(SessionError.Server(422, message)), outcome)
        }

    @Test
    fun `a local-only schedule is refused without a request where the server cannot do it`() =
        runTest {
            val outcome = answering().schedule(draft.copy(visibility = Visibility.LocalOnly), at)
            assertEquals(Outcome.Failure(SessionError.Unsupported(Capability.LocalOnlyPosts)), outcome)
            assertTrue(requests.isEmpty())
        }

    @Test
    fun `a quote schedule is refused without a request where the server cannot do it`() =
        runTest {
            val outcome = answering().schedule(draft.copy(quoteId = "q1"), at)
            assertEquals(Outcome.Failure(SessionError.Unsupported(Capability.QuotePosting)), outcome)
            assertTrue(requests.isEmpty())
        }
}
