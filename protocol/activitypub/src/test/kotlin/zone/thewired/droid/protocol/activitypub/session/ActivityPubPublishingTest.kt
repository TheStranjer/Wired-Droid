package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.forms.FormDataContent
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.fullPath
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.PollOption
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PollDraft
import zone.thewired.droid.core.protocol.session.PostDraft
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.ActivityPub
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.mapping.toPost
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ActivityPubPublishingTest {
    private val account = AccountKey(ActivityPub.ID, ServerAddress("example.social"), "1")
    private val requests = mutableListOf<HttpRequestData>()
    private val statusJson = Fixtures.read("api/status-plain.json")

    private fun publishing(
        capabilities: Capabilities = Capabilities(emptySet()),
        handler: MockRequestHandler,
    ): ActivityPubPublishing {
        val engine =
            MockEngine { request ->
                requests += request
                handler(this, request)
            }
        val http = HttpClient(engine)
        val api = ApiClient(http = http, server = account.server, token = "token", log = LogSink { _, _, _ -> })
        return ActivityPubPublishing(api = api, account = account, capabilities = capabilities)
    }

    private fun answering(
        body: String = statusJson,
        status: HttpStatusCode = HttpStatusCode.OK,
        capabilities: Capabilities = Capabilities(emptySet()),
    ): ActivityPubPublishing = publishing(capabilities = capabilities) { respond(content = body, status = status) }

    private fun sentJson(request: HttpRequestData = requests.single()): JsonElement =
        ApiJson.parseToJsonElement(assertIs<TextContent>(request.body).text)

    @Test
    fun `a minimal draft sends only the text and the visibility`() =
        runTest {
            val outcome = answering().publish(PostDraft(text = "hello", visibility = Visibility.Public))
            val expected = ApiJson.decodeFromString<StatusEntity>(statusJson).toPost("example.social")
            assertEquals(Outcome.Success(expected), outcome)
            val request = requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/v1/statuses", request.url.fullPath)
            assertEquals(
                buildJsonObject {
                    put("status", "hello")
                    put("visibility", "public")
                },
                sentJson(),
            )
        }

    @Test
    fun `a full draft sends the warning, media, poll and reply`() =
        runTest {
            val draft =
                PostDraft(
                    text = "look",
                    visibility = Visibility.Unlisted,
                    spoilerText = "food",
                    isSensitive = true,
                    mediaIds = listOf("m1", "m2"),
                    poll = PollDraft(options = listOf("yes", "no"), expiresInSeconds = 3600, isMultipleChoice = true),
                    replyToId = "42",
                )
            assertIs<Outcome.Success<*>>(answering().publish(draft))
            val expected =
                buildJsonObject {
                    put("status", "look")
                    put("visibility", "unlisted")
                    put("spoiler_text", "food")
                    put("sensitive", true)
                    put("media_ids", buildJsonArray { listOf("m1", "m2").forEach { add(JsonPrimitive(it)) } })
                    put("in_reply_to_id", "42")
                    put(
                        "poll",
                        buildJsonObject {
                            putJsonArray("options") { listOf("yes", "no").forEach { add(JsonPrimitive(it)) } }
                            put("expires_in", 3600)
                            put("multiple", true)
                        },
                    )
                }
            assertEquals(expected, sentJson())
        }

    @Test
    fun `a markdown draft says so to a server that formats markdown`() =
        runTest {
            val publishing = answering(capabilities = Capabilities(setOf(Capability.MarkdownPosts)))
            val draft = PostDraft(text = "**hi**", visibility = Visibility.Public, isMarkdown = true)
            assertIs<Outcome.Success<*>>(publishing.publish(draft))
            assertEquals(JsonPrimitive("text/markdown"), (sentJson() as JsonObject)["content_type"])
        }

    @Test
    fun `a markdown draft goes as plain text to a server without markdown`() =
        runTest {
            val draft = PostDraft(text = "**hi**", visibility = Visibility.Public, isMarkdown = true)
            assertIs<Outcome.Success<*>>(answering().publish(draft))
            assertEquals(false, (sentJson() as JsonObject).containsKey("content_type"))
        }

    @Test
    fun `a plain draft sends no content type even where markdown is possible`() =
        runTest {
            val publishing = answering(capabilities = Capabilities(setOf(Capability.MarkdownPosts)))
            val draft = PostDraft(text = "**hi**", visibility = Visibility.Public, isMarkdown = false)
            assertIs<Outcome.Success<*>>(publishing.publish(draft))
            assertEquals(false, (sentJson() as JsonObject).containsKey("content_type"))
        }

    @Test
    fun `a draft's language is sent`() =
        runTest {
            val draft = PostDraft(text = "hallo", visibility = Visibility.Public, language = "de")
            assertIs<Outcome.Success<*>>(answering().publish(draft))
            assertEquals(JsonPrimitive("de"), (sentJson() as JsonObject)["language"])
        }

    @Test
    fun `a draft without a language sends none`() =
        runTest {
            assertIs<Outcome.Success<*>>(answering().publish(PostDraft(text = "x", visibility = Visibility.Public)))
            assertEquals(false, (sentJson() as JsonObject).containsKey("language"))
        }

    @Test
    fun `a blank warning is left out`() =
        runTest {
            val draft = PostDraft(text = "x", visibility = Visibility.Public, spoilerText = "  ")
            assertIs<Outcome.Success<*>>(answering().publish(draft))
            assertEquals(false, (sentJson() as JsonObject).containsKey("spoiler_text"))
        }

    @Test
    fun `each visibility has its wire name`() =
        runTest {
            val names =
                mapOf(
                    Visibility.Public to "public",
                    Visibility.Unlisted to "unlisted",
                    Visibility.FollowersOnly to "private",
                    Visibility.Direct to "direct",
                    Visibility.LocalOnly to "local",
                )
            val publishing = answering(capabilities = Capabilities(setOf(Capability.LocalOnlyPosts)))
            names.forEach { (visibility, _) ->
                assertIs<Outcome.Success<*>>(publishing.publish(PostDraft(text = "x", visibility = visibility)))
            }
            val sent =
                requests.map { (sentJson(it) as JsonObject)["visibility"] }
            assertEquals(names.values.map { JsonPrimitive(it) }, sent)
        }

    @Test
    fun `every post carries a different idempotency key`() =
        runTest {
            val publishing = answering()
            repeat(
                2,
            ) {
                assertIs<Outcome.Success<*>>(
                    publishing.publish(PostDraft(text = "x", visibility = Visibility.Public)),
                )
            }
            val keys = requests.map { it.headers["Idempotency-Key"] }
            assertTrue(keys.all { !it.isNullOrBlank() })
            assertNotEquals(keys[0], keys[1])
        }

    @Test
    fun `a draft's own idempotency key is sent on every try`() =
        runTest {
            val publishing = answering()
            val draft = PostDraft(text = "x", visibility = Visibility.Public, idempotencyKey = "k1")
            repeat(2) { assertIs<Outcome.Success<*>>(publishing.publish(draft)) }
            assertEquals(listOf<String?>("k1", "k1"), requests.map { it.headers["Idempotency-Key"] })
        }

    @Test
    fun `a local-only post is refused without a request when the server cannot do it`() =
        runTest {
            val outcome = answering().publish(PostDraft(text = "x", visibility = Visibility.LocalOnly))
            assertEquals(Outcome.Failure(SessionError.Unsupported(Capability.LocalOnlyPosts)), outcome)
            assertTrue(requests.isEmpty())
        }

    @Test
    fun `a local-only post is sent when the server can do it`() =
        runTest {
            val publishing = answering(capabilities = Capabilities(setOf(Capability.LocalOnlyPosts)))
            val outcome = publishing.publish(PostDraft(text = "x", visibility = Visibility.LocalOnly))
            assertIs<Outcome.Success<*>>(outcome)
            assertEquals(1, requests.size)
        }

    @Test
    fun `a quote is sent under both names`() =
        runTest {
            val capabilities = Capabilities(setOf(Capability.QuotePosting))
            val draft = PostDraft(text = "x", visibility = Visibility.Public, quoteId = "q1")
            assertIs<Outcome.Success<*>>(answering(capabilities = capabilities).publish(draft))
            val sent = sentJson() as JsonObject
            assertEquals(JsonPrimitive("q1"), sent["quoted_status_id"])
            assertEquals(JsonPrimitive("q1"), sent["quote_id"])
        }

    @Test
    fun `a quote does not depend on local-only posts`() =
        runTest {
            val capabilities = Capabilities(setOf(Capability.QuotePosting, Capability.LocalOnlyPosts))
            val draft = PostDraft(text = "x", visibility = Visibility.Public, quoteId = "q1")
            assertIs<Outcome.Success<*>>(answering(capabilities = capabilities).publish(draft))
            val sent = sentJson() as JsonObject
            assertEquals(JsonPrimitive("q1"), sent["quoted_status_id"])
            assertEquals(JsonPrimitive("q1"), sent["quote_id"])
        }

    @Test
    fun `a quote is refused without a request when the server cannot do it`() =
        runTest {
            val draft = PostDraft(text = "x", visibility = Visibility.Public, quoteId = "q1")
            val outcome = answering().publish(draft)
            assertEquals(Outcome.Failure(SessionError.Unsupported(Capability.QuotePosting)), outcome)
            assertTrue(requests.isEmpty())
        }

    @Test
    fun `a post without a quote sends neither quote key`() =
        runTest {
            val capabilities = Capabilities(setOf(Capability.QuotePosting, Capability.LocalOnlyPosts))
            val draft = PostDraft(text = "x", visibility = Visibility.Public)
            assertIs<Outcome.Success<*>>(answering(capabilities = capabilities).publish(draft))
            val sent = sentJson() as JsonObject
            assertEquals(false, sent.containsKey("quote_id"))
            assertEquals(false, sent.containsKey("quoted_status_id"))
        }

    @Test
    fun `a reply sends its addressed accounts as to, local ones by nickname`() =
        runTest {
            val draft =
                PostDraft(
                    text = "hi",
                    visibility = Visibility.Public,
                    replyToId = "42",
                    addressed = listOf(Handle("lain", "example.social"), Handle("alice", "a.example")),
                )
            assertIs<Outcome.Success<*>>(answering(capabilities = addressing).publish(draft))
            val expected =
                buildJsonObject {
                    put("status", "hi")
                    put("visibility", "public")
                    put("in_reply_to_id", "42")
                    putJsonArray("to") { listOf("lain", "alice@a.example").forEach { add(JsonPrimitive(it)) } }
                }
            assertEquals(expected, sentJson())
        }

    @Test
    fun `handles typed in the text join the addressed ones`() =
        runTest {
            val draft =
                PostDraft(
                    text = "thanks @bob@b.example and @carol, mail me@x.example or see @alice@a.example.",
                    visibility = Visibility.Public,
                    addressed = listOf(Handle("alice", "a.example")),
                )
            assertIs<Outcome.Success<*>>(answering(capabilities = addressing).publish(draft))
            val expected =
                buildJsonArray {
                    listOf("alice@a.example", "bob@b.example", "carol").forEach { add(JsonPrimitive(it)) }
                }
            assertEquals(expected, (sentJson() as JsonObject)["to"])
        }

    @Test
    fun `a draft that addresses nobody sends no to`() =
        runTest {
            val draft = PostDraft(text = "@bob@b.example hi", visibility = Visibility.Public)
            assertIs<Outcome.Success<*>>(answering(capabilities = addressing).publish(draft))
            assertEquals(false, (sentJson() as JsonObject).containsKey("to"))
        }

    @Test
    fun `a server without explicit addressing gets no to`() =
        runTest {
            val draft =
                PostDraft(
                    text = "hi",
                    visibility = Visibility.Public,
                    addressed = listOf(Handle("alice", "a.example")),
                )
            assertIs<Outcome.Success<*>>(answering().publish(draft))
            assertEquals(false, (sentJson() as JsonObject).containsKey("to"))
        }

    @Test
    fun `a rejected post reports the server's message`() =
        runTest {
            val outcome =
                answering(body = """{"error": "Validation failed"}""", status = HttpStatusCode.UnprocessableEntity)
                    .publish(PostDraft(text = "", visibility = Visibility.Public))
            assertEquals(Outcome.Failure(SessionError.Server(422, "Validation failed")), outcome)
        }

    @Test
    fun `delete removes the post at its path`() =
        runTest {
            val outcome = answering().delete("77")
            assertEquals(Outcome.Success(Unit), outcome)
            assertEquals(HttpMethod.Delete, requests.single().method)
            assertEquals("/api/v1/statuses/77", requests.single().url.fullPath)
        }

    @Test
    fun `delete reports a missing post`() =
        runTest {
            val outcome = answering(body = "", status = HttpStatusCode.NotFound).delete("77")
            assertEquals(Outcome.Failure(SessionError.NotFound), outcome)
        }

    @Test
    fun `upload sends the file and description as multipart and maps a ready answer`() =
        runTest {
            val outcome = answering(body = READY).upload(cat)
            val expected =
                MediaAttachment(
                    id = "5",
                    type = MediaType.Image,
                    url = "https://example.social/cat.png",
                    previewUrl = null,
                    description = "a cat",
                    blurhash = null,
                    width = null,
                    height = null,
                )
            assertEquals(Outcome.Success(expected), outcome)
            val request = requests.single()
            assertEquals("/api/v2/media", request.url.fullPath)
            val text =
                request.body
                    .toByteArray()
                    .toString(Charsets.ISO_8859_1)
                    .replace("\"", "")
            assertTrue(text.contains("name=file"), text)
            assertTrue(text.contains("filename=cat.png"), text)
            assertTrue(text.contains("${HttpHeaders.ContentType}: image/png"), text)
            assertTrue(text.contains("name=description"), text)
            assertTrue(text.contains("a cat"), text)
            assertTrue(text.contains("PNGDATA"), text)
        }

    @Test
    fun `upload accepts a processing answer without a url`() =
        runTest {
            val outcome = answering(body = PROCESSING, status = HttpStatusCode.Accepted).upload(cat)
            val attachment = assertIs<Outcome.Success<MediaAttachment>>(outcome).value
            assertEquals("6", attachment.id)
            assertEquals("", attachment.url)
            assertNull(attachment.previewUrl)
        }

    @Test
    fun `upload falls back to the older endpoint when the newer one is missing`() =
        runTest {
            val publishing =
                publishing { request ->
                    if (request.url.fullPath == "/api/v2/media") {
                        respond(content = "", status = HttpStatusCode.NotFound)
                    } else {
                        respond(content = READY, status = HttpStatusCode.OK)
                    }
                }
            val outcome = publishing.upload(cat)
            assertIs<Outcome.Success<MediaAttachment>>(outcome)
            assertEquals(listOf("/api/v2/media", "/api/v1/media"), requests.map { it.url.fullPath })
            val retry =
                requests
                    .last()
                    .body
                    .toByteArray()
                    .toString(Charsets.ISO_8859_1)
            assertTrue(retry.contains("PNGDATA"))
        }

    @Test
    fun `upload does not retry other failures`() =
        runTest {
            val outcome =
                answering(
                    body = """{"error": "Too big"}""",
                    status = HttpStatusCode.UnprocessableEntity,
                ).upload(cat)
            assertEquals(Outcome.Failure(SessionError.Server(422, "Too big")), outcome)
            assertEquals(1, requests.size)
        }

    @Test
    fun `upload reports an answer that is not a media attachment`() =
        runTest {
            val outcome = answering(body = """{"type":"image"}""").upload(cat)
            assertEquals(Outcome.Failure(SessionError.Server(200, "unreadable answer")), outcome)
        }

    @Test
    fun `vote posts every choice as a form`() =
        runTest {
            val outcome = answering(body = POLL).vote("8", listOf(0, 2))
            val expected =
                Poll(
                    id = "8",
                    options = listOf(PollOption("a", 1), PollOption("b", 0), PollOption("c", 2)),
                    expiresAt = null,
                    isExpired = false,
                    isMultipleChoice = true,
                    votesCount = 3,
                    votersCount = 2,
                    ownVotes = listOf(0, 2),
                    hasVoted = true,
                )
            assertEquals(Outcome.Success(expected), outcome)
            val request = requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/v1/polls/8/votes", request.url.fullPath)
            val form = assertIs<FormDataContent>(request.body).formData
            assertEquals(listOf("0", "2"), form.getAll("choices[]"))
        }

    @Test
    fun `vote reports a failure`() =
        runTest {
            val outcome =
                answering(body = """{"error": "Poll has ended"}""", status = HttpStatusCode.UnprocessableEntity)
                    .vote("8", listOf(1))
            assertEquals(Outcome.Failure(SessionError.Server(422, "Poll has ended")), outcome)
        }

    private companion object {
        val addressing = Capabilities(setOf(Capability.ExplicitAddressing))
        val cat =
            MediaUpload(
                fileName = "cat.png",
                mimeType = "image/png",
                description = "a cat",
                bytes = "PNGDATA".toByteArray(),
            )
        const val READY = """{"id":"5","type":"image","url":"https://example.social/cat.png","description":"a cat"}"""
        const val PROCESSING = """{"id":"6","type":"video","url":null}"""
        const val POLL =
            """{"id":"8","multiple":true,"votes_count":3,"voters_count":2,"voted":true,"own_votes":[0,2],""" +
                """"options":[{"title":"a","votes_count":1},{"title":"b","votes_count":0},""" +
                """{"title":"c","votes_count":2}]}"""
    }
}
