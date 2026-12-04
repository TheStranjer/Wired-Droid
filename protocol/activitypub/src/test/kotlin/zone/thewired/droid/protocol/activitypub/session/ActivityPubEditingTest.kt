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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostEdit
import zone.thewired.droid.core.protocol.session.PostSource
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.ActivityPub
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusSourceEntity
import zone.thewired.droid.protocol.activitypub.mapping.toPost
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ActivityPubEditingTest {
    private val account = AccountKey(ActivityPub.ID, ServerAddress("example.social"), "1")
    private val requests = mutableListOf<HttpRequestData>()
    private val statusJson = Fixtures.read("api/status-plain.json")
    private val editing = Capabilities(setOf(Capability.Editing))
    private val formatting = Capabilities(setOf(Capability.Editing, Capability.MarkdownPosts))

    private fun answering(
        body: String = statusJson,
        status: HttpStatusCode = HttpStatusCode.OK,
        capabilities: Capabilities = editing,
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

    private fun sentJson(): JsonElement = ApiJson.parseToJsonElement(assertIs<TextContent>(requests.single().body).text)

    private fun sentObject(): JsonObject = assertIs<JsonObject>(sentJson())

    @Test
    fun `source reads the typed text`() =
        runTest {
            listOf("api/status-source.json", "api/status-source-pleroma.json").forEach { fixture ->
                requests.clear()

                val outcome = answering(body = Fixtures.read(fixture)).source("110")

                assertEquals(Outcome.Success(PostSource(text = "hello **world**", spoilerText = "cw")), outcome)
                val request = requests.single()
                assertEquals(HttpMethod.Get, request.method)
                assertEquals("/api/v1/statuses/110/source", request.url.fullPath)
            }
        }

    @Test
    fun `the source answer names its post`() {
        val entity = ApiJson.decodeFromString<StatusSourceEntity>(Fixtures.read("api/status-source.json"))

        assertEquals("110", entity.id)
    }

    @Test
    fun `source passes a failure through`() =
        runTest {
            val outcome = answering(body = "", status = HttpStatusCode.NotFound).source("110")

            assertEquals(Outcome.Failure(SessionError.NotFound), outcome)
        }

    @Test
    fun `edit puts the new version`() =
        runTest {
            val outcome = answering().edit("110", PostEdit(text = "new", spoilerText = "cw", mediaIds = listOf("m1")))

            val expected = ApiJson.decodeFromString<StatusEntity>(statusJson).toPost("example.social")
            assertEquals(Outcome.Success(expected), outcome)
            val request = requests.single()
            assertEquals(HttpMethod.Put, request.method)
            assertEquals("/api/v1/statuses/110", request.url.fullPath)
            assertEquals(
                buildJsonObject {
                    put("status", "new")
                    put("spoiler_text", "cw")
                    put("sensitive", false)
                    put("media_ids", buildJsonArray { add(JsonPrimitive("m1")) })
                },
                sentJson(),
            )
        }

    @Test
    fun `edit sends changed descriptions`() =
        runTest {
            val edit = PostEdit(text = "new", mediaIds = listOf("m1"), mediaDescriptions = mapOf("m1" to "a cat"))

            assertIs<Outcome.Success<*>>(answering().edit("110", edit))

            val expected =
                buildJsonArray {
                    addJsonObject {
                        put("id", "m1")
                        put("description", "a cat")
                    }
                }
            assertEquals(expected, sentObject()["media_attributes"])
        }

    @Test
    fun `edit sends an empty warning and no media, so both are removed`() =
        runTest {
            assertIs<Outcome.Success<*>>(answering().edit("110", PostEdit(text = "new")))

            assertEquals(JsonPrimitive(""), sentObject()["spoiler_text"])
            assertEquals(JsonArray(emptyList()), sentObject()["media_ids"])
        }

    @Test
    fun `edit sends markdown only where the server takes it`() =
        runTest {
            val edit = PostEdit(text = "**hi**", isMarkdown = true)

            assertIs<Outcome.Success<*>>(answering(capabilities = formatting).edit("110", edit))
            assertEquals(JsonPrimitive("text/markdown"), sentObject()["content_type"])

            requests.clear()
            assertIs<Outcome.Success<*>>(answering().edit("110", edit))
            assertTrue("content_type" !in sentObject())
        }

    @Test
    fun `edit is unsupported without editing`() =
        runTest {
            val outcome = answering(capabilities = Capabilities(emptySet())).edit("110", PostEdit(text = "new"))

            assertEquals(Outcome.Failure(SessionError.Unsupported(capability = Capability.Editing)), outcome)
            assertTrue(requests.isEmpty())
        }

    @Test
    fun `edit passes a failure through`() =
        runTest {
            val outcome =
                answering(body = """{"error": "Validation failed"}""", status = HttpStatusCode.UnprocessableEntity)
                    .edit("110", PostEdit(text = ""))

            assertEquals(Outcome.Failure(SessionError.Server(422, "Validation failed")), outcome)
        }
}
