package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.fullPath
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.isProcessed
import zone.thewired.droid.protocol.activitypub.ActivityPub
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ActivityPubMediaTest {
    private val account = AccountKey(ActivityPub.ID, ServerAddress("example.social"), "1")
    private val requests = mutableListOf<HttpRequestData>()

    private fun publishing(handler: MockRequestHandler): ActivityPubPublishing {
        val engine =
            MockEngine { request ->
                requests += request
                handler(this, request)
            }
        val http = HttpClient(engine)
        val api = ApiClient(http = http, server = account.server, token = "token", log = LogSink { _, _, _ -> })
        return ActivityPubPublishing(api = api, account = account, capabilities = Capabilities(emptySet()))
    }

    private fun answering(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ): ActivityPubPublishing = publishing { respond(content = body, status = status) }

    private fun attachmentOf(outcome: Outcome<MediaAttachment>): MediaAttachment =
        assertIs<Outcome.Success<MediaAttachment>>(outcome).value

    @Test
    fun `media reads a file the server still processes as not processed`() =
        runTest {
            val publishing = answering(MASTODON_PROCESSING, status = HttpStatusCode.PartialContent)
            val attachment = attachmentOf(publishing.media("113"))
            assertEquals("113", attachment.id)
            assertFalse(attachment.isProcessed)
            assertEquals(
                "https://mastodon.test/system/media_attachments/files/113/small/clip.png",
                attachment.previewUrl,
            )
            val request = requests.single()
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/api/v1/media/113", request.url.fullPath)
        }

    @Test
    fun `media reads a processed file from Mastodon`() =
        runTest {
            val attachment = attachmentOf(answering(MASTODON_READY).media("113"))
            assertTrue(attachment.isProcessed)
        }

    @Test
    fun `media reads a processed file from a Pleroma-dialect server`() =
        runTest {
            val attachment = attachmentOf(answering(PLEROMA_READY).media("9"))
            assertTrue(attachment.isProcessed)
            assertEquals("a cat", attachment.description)
        }

    @Test
    fun `media reports a file that is gone`() =
        runTest {
            val publishing = answering("""{"error":"Record not found"}""", status = HttpStatusCode.NotFound)
            assertEquals(Outcome.Failure(SessionError.NotFound), publishing.media("113"))
        }

    @Test
    fun `media escapes the id in the path`() =
        runTest {
            assertIs<Outcome.Success<MediaAttachment>>(answering(PLEROMA_READY).media("a/b"))
            assertEquals("/api/v1/media/a%2Fb", requests.single().url.fullPath)
        }

    @Test
    fun `describeMedia puts the description as json and maps the answer`() =
        runTest {
            val attachment = attachmentOf(answering(PLEROMA_READY).describeMedia("9", "a cat"))
            assertEquals("9", attachment.id)
            assertEquals("https://pleroma.test/media/cat.png", attachment.url)
            assertEquals("a cat", attachment.description)
            val request = requests.single()
            assertEquals(HttpMethod.Put, request.method)
            assertEquals("/api/v1/media/9", request.url.fullPath)
            val sent = assertIs<TextContent>(request.body)
            assertEquals("""{"description":"a cat"}""", sent.text)
            assertEquals(ContentType.Application.Json, sent.contentType.withoutParameters())
        }

    @Test
    fun `describeMedia passes a failure through`() =
        runTest {
            val publishing =
                answering("""{"error":"Description too long"}""", status = HttpStatusCode.UnprocessableEntity)
            assertEquals(
                Outcome.Failure(SessionError.Server(422, "Description too long")),
                publishing.describeMedia("9", "a cat"),
            )
        }

    private companion object {
        /** Mastodon, `GET /api/v1/media/:id` while a video is processed (HTTP 206). */
        const val MASTODON_PROCESSING =
            """{"id":"113","type":"gifv","url":null,""" +
                """"preview_url":"https://mastodon.test/system/media_attachments/files/113/small/clip.png",""" +
                """"description":null,"blurhash":null,"meta":null}"""

        /** Mastodon, the same file once processed (HTTP 200). */
        const val MASTODON_READY =
            """{"id":"113","type":"gifv",""" +
                """"url":"https://mastodon.test/system/media_attachments/files/113/original/clip.mp4",""" +
                """"preview_url":"https://mastodon.test/system/media_attachments/files/113/small/clip.png",""" +
                """"description":"a cat","blurhash":null,"meta":null}"""

        /** Pleroma, Akkoma and Wired answer the same shape, always processed (HTTP 200). */
        const val PLEROMA_READY =
            """{"id":"9","type":"image","url":"https://pleroma.test/media/cat.png",""" +
                """"preview_url":"https://pleroma.test/media/cat.png","description":"a cat",""" +
                """"pleroma":{"mime_type":"image/png"}}"""
    }
}
