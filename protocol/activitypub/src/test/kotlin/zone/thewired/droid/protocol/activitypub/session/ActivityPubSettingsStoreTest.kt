package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.protocol.activitypub.ActivityPub
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ActivityPubSettingsStoreTest {
    private val account = AccountKey(ActivityPub.ID, ServerAddress("example.social"), "1")
    private val requests = mutableListOf<HttpRequestData>()
    private val unsupported = Outcome.Failure(SessionError.Unsupported(capability = Capability.SettingsStore))

    private fun store(
        features: Set<Capability> = setOf(Capability.SettingsStore),
        status: HttpStatusCode = HttpStatusCode.OK,
        body: String = "{}",
    ): ActivityPubSettingsStore {
        val engine =
            MockEngine { request ->
                requests += request
                respond(
                    content = body,
                    status = status,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        val api =
            ApiClient(
                http = HttpClient(engine),
                server = account.server,
                token = "token",
                log = LogSink { _, _, _ -> },
            )
        return ActivityPubSettingsStore(api = api, account = account, capabilities = Capabilities(features))
    }

    @Test
    fun `read answers the stored object as text`() =
        runTest {
            val outcome = store(body = """{"themeId":"lain","version":1}""").read("wired-droid")
            assertEquals(Outcome.Success("""{"themeId":"lain","version":1}"""), outcome)
            assertEquals(HttpMethod.Get, requests.single().method)
            assertEquals("/api/v1/pleroma/settings/wired-droid", requests.single().url.encodedPath)
        }

    @Test
    fun `read answers null for an empty object`() =
        runTest {
            assertEquals(Outcome.Success(null), store(body = "{}").read("wired-droid"))
        }

    @Test
    fun `read passes a server failure on`() =
        runTest {
            val outcome = store(status = HttpStatusCode.Unauthorized).read("wired-droid")
            assertEquals(Outcome.Failure(SessionError.Unauthorized), outcome)
        }

    @Test
    fun `write patches the document as json`() =
        runTest {
            val outcome = store(body = """{"themeId":"lain"}""").write("wired-droid", """{"themeId":"lain"}""")
            assertEquals(Outcome.Success(Unit), outcome)
            val request = requests.single()
            assertEquals(HttpMethod.Patch, request.method)
            assertEquals("/api/v1/pleroma/settings/wired-droid", request.url.encodedPath)
            assertEquals("""{"themeId":"lain"}""", assertIs<TextContent>(request.body).text)
        }

    @Test
    fun `write refuses a document that is not a json object without a request`() =
        runTest {
            val outcome = store().write("wired-droid", "[1]")
            assertIs<SessionError.Server>(assertIs<Outcome.Failure>(outcome).error)
            assertTrue(requests.isEmpty())
        }

    @Test
    fun `write passes a server failure on`() =
        runTest {
            val outcome = store(status = HttpStatusCode.TooManyRequests).write("wired-droid", "{}")
            assertEquals(Outcome.Failure(SessionError.RateLimited(retryAfterSeconds = null)), outcome)
        }

    @Test
    fun `both functions are unsupported without the capability and send nothing`() =
        runTest {
            val bare = store(features = emptySet())
            assertEquals(unsupported, bare.read("wired-droid"))
            assertEquals(unsupported, bare.write("wired-droid", "{}"))
            assertTrue(requests.isEmpty())
        }
}
