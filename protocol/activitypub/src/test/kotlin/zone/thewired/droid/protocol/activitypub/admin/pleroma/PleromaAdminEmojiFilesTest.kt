package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The path of a pack's emoji files. */
private const val FILES = "/api/v1/pleroma/emoji/packs/files"

/** The path of another server's packs. */
private const val REMOTE = "/api/v1/pleroma/emoji/packs/remote"

/** The path that downloads another server's pack. */
private const val DOWNLOAD = "/api/v1/pleroma/emoji/packs/download"

/** The path that installs an uploaded zip. */
private const val ZIP = "/api/v1/pleroma/emoji/packs/download_zip"

/** The path that registers the packs on disk. */
private const val IMPORT = "/api/v1/pleroma/emoji/packs/import"

class PleromaAdminEmojiFilesTest {
    /** The image the tests add. */
    private val upload =
        MediaUpload(fileName = "new.png", mimeType = "image/png", description = "", bytes = "PNGDATA".toByteArray())

    /** A server answering [body] with [status] on [path]. */
    private fun server(
        path: String,
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) = MockApi(mapOf(path to MockAnswer(body = body, status = status)))

    /** The emoji packs of the server [mock]. */
    private fun packsOf(mock: MockApi) = PleromaAdminEmojiPacks(api = mock.client, localHost = "example.social")

    /** What a call that must have worked produced. */
    private fun <T> valueOf(outcome: Outcome<T>): T =
        (outcome as? Outcome.Success)?.value ?: error("Expected a success, got $outcome")

    /** The method and path of this request. */
    private fun HttpRequestData.line() = method to url.encodedPath

    /** The multipart body of [request] as text, without quotes. */
    private suspend fun bodyText(request: HttpRequestData): String =
        request.body
            .toByteArray()
            .toString(Charsets.ISO_8859_1)
            .replace("\"", "")

    /** The names of the form parts in [text], in order. */
    private fun partNames(text: String): List<String> =
        Regex("""(?<=[ ;])name=([^\r\n;]+)""").findAll(text).map { it.groupValues[1] }.toList()

    /** The JSON text the only request to [mock] sent. */
    private fun sentJson(mock: MockApi) = assertIs<TextContent>(mock.requests.single().body).text

    /** The JSON sent when downloading "blobs" from other.example as [saveAs]. */
    private suspend fun downloadBody(saveAs: String): String {
        val mock = server(DOWNLOAD, """"ok"""")
        assertEquals(Outcome.Success(Unit), packsOf(mock).download("other.example", "blobs", saveAs))
        assertEquals(HttpMethod.Post to DOWNLOAD, mock.requests.single().line())
        return sentJson(mock)
    }

    @Test
    fun `adds an emoji from an image file`() =
        runTest {
            val mock = server(FILES, Fixtures.read("api/admin/emoji-files.json"))

            assertEquals(Outcome.Success(Unit), packsOf(mock).addEmoji("blobs", "new", upload))

            val request = mock.requests.single()
            val text = bodyText(request)
            assertEquals(HttpMethod.Post to FILES, request.line())
            assertEquals("blobs", mock.parameters()["name"])
            assertEquals(listOf("shortcode", "filename", "file"), partNames(text))
            assertTrue("PNGDATA" in text)
            assertTrue("filename=new.png" in text)
        }

    @Test
    fun `a shortcode already in use is refused`() =
        runTest {
            val body = """{"error":"An emoji with the \"new\" shortcode already exists"}"""
            val mock = server(FILES, body, HttpStatusCode.Conflict)

            assertEquals(
                Outcome.Failure(SessionError.Server(409, """An emoji with the "new" shortcode already exists""")),
                packsOf(mock).addEmoji("blobs", "new", upload),
            )
        }

    @Test
    fun `renames an emoji and keeps its file`() =
        runTest {
            val mock = server(FILES, Fixtures.read("api/admin/emoji-files.json"))
            val emoji = AdminPackEmoji("blob", "blob.png", "https://example.social/emoji/blobs/blob.png")

            assertEquals(Outcome.Success(Unit), packsOf(mock).renameEmoji("blobs", emoji, "blob2"))

            assertEquals(HttpMethod.Patch to FILES, mock.requests.single().line())
            assertEquals("blobs", mock.parameters()["name"])
            assertEquals(
                """{"shortcode":"blob","new_shortcode":"blob2","new_filename":"blob.png","force":false}""",
                sentJson(mock),
            )
        }

    @Test
    fun `deletes an emoji`() =
        runTest {
            val mock = server(FILES, Fixtures.read("api/admin/emoji-files.json"))

            assertEquals(Outcome.Success(Unit), packsOf(mock).deleteEmoji("blobs", "blob"))

            assertEquals(HttpMethod.Delete to FILES, mock.requests.single().line())
            assertEquals("blobs", mock.parameters()["name"])
            assertEquals("blob", mock.parameters()["shortcode"])
        }

    @Test
    fun `deleting an unknown emoji passes the server's reason on`() =
        runTest {
            val mock = server(FILES, """{"error":"Emoji \"x\" does not exist"}""", HttpStatusCode.BadRequest)

            assertEquals(
                Outcome.Failure(SessionError.Server(400, """Emoji "x" does not exist""")),
                packsOf(mock).deleteEmoji("blobs", "x"),
            )
        }

    @Test
    fun `lists another server's packs over https`() =
        runTest {
            val mock = server(REMOTE, Fixtures.read("api/admin/emoji-packs.json"))

            val page = valueOf(packsOf(mock).remotePacks("http://other.example/", null))

            assertEquals(HttpMethod.Get to REMOTE, mock.requests.single().line())
            assertEquals("https://other.example", mock.parameters()["url"])
            assertEquals("1", mock.parameters()["page"])
            assertEquals("30", mock.parameters()["page_size"])
            assertEquals(listOf("blobs", "my pack"), page.items.map { it.name })
            assertNull(page.next)
        }

    @Test
    fun `a bare host name gets https too`() =
        runTest {
            val mock = server(REMOTE, """{"count":70,"packs":{}}""")

            val page = valueOf(packsOf(mock).remotePacks(" other.example ", Cursor("page=2")))

            assertEquals("https://other.example", mock.parameters()["url"])
            assertEquals("2", mock.parameters()["page"])
            assertEquals(Cursor("page=3"), page.next)
        }

    @Test
    fun `an unreachable server fails with its reason`() =
        runTest {
            val body = """{"error":"Could not fetch the pack list"}"""
            val mock = server(REMOTE, body, HttpStatusCode.InternalServerError)

            assertEquals(
                Outcome.Failure(SessionError.Server(500, "Could not fetch the pack list")),
                packsOf(mock).remotePacks("other.example", null),
            )
        }

    @Test
    fun `downloads a pack under its own name`() =
        runTest {
            assertEquals("""{"url":"https://other.example","name":"blobs"}""", downloadBody("blobs"))
        }

    @Test
    fun `downloads a pack under a new name`() =
        runTest {
            assertEquals(
                """{"url":"https://other.example","name":"blobs","as":"theirblobs"}""",
                downloadBody(" theirblobs "),
            )
        }

    @Test
    fun `a blank new name keeps the remote one`() =
        runTest {
            assertEquals("""{"url":"https://other.example","name":"blobs"}""", downloadBody("  "))
        }

    @Test
    fun `imports the packs found on disk`() =
        runTest {
            val mock = server(IMPORT, Fixtures.read("api/admin/emoji-import.json"))

            assertEquals(Outcome.Success(listOf("blobs", "cats")), packsOf(mock).importFromDisk())
            assertEquals(HttpMethod.Get to IMPORT, mock.requests.single().line())
        }

    @Test
    fun `uploads a zip as a new pack`() =
        runTest {
            val mock = server(ZIP, """"ok"""")
            val archive =
                MediaUpload(
                    fileName = "blobs.zip",
                    mimeType = "application/zip",
                    description = "",
                    bytes = "ZIPDATA".toByteArray(),
                )

            assertEquals(Outcome.Success(Unit), packsOf(mock).uploadArchive("zipped", archive))

            val request = mock.requests.single()
            val text = bodyText(request)
            assertEquals(HttpMethod.Post to ZIP, request.line())
            assertEquals(listOf("name", "file"), partNames(text))
            assertTrue("ZIPDATA" in text)
        }
}
