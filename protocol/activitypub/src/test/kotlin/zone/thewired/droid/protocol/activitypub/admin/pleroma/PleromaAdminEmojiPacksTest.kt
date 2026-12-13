package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
import zone.thewired.droid.core.protocol.session.Cursor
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

/** The path of one pack. */
private const val PACK = "/api/v1/pleroma/emoji/pack"

/** The path of the local packs. */
private const val PACKS = "/api/v1/pleroma/emoji/packs"

/** The path that makes the server read its emoji again. */
private const val RELOAD = "/api/v1/pleroma/admin/reload_emoji"

class PleromaAdminEmojiPacksTest {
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

    /** The method, path and pack name of this request. */
    private fun HttpRequestData.summary() = Triple(method, url.encodedPath, url.parameters["name"])

    /** The paging parameters of the only request to [mock]. */
    private fun paging(mock: MockApi) = mock.parameters()["page"] to mock.parameters()["page_size"]

    @Test
    fun `lists a page of packs with their metadata`() =
        runTest {
            val mock = server(PACKS, Fixtures.read("api/admin/emoji-packs.json"))

            val page = valueOf(packsOf(mock).packs(null))
            val blobs = page.items.first()

            assertEquals(listOf("blobs", "my pack"), page.items.map { it.name })
            assertEquals(2, blobs.emojiCount)
            assertEquals("Blob emoji", blobs.metadata.description)
            assertTrue(blobs.metadata.isShared)
            assertTrue(blobs.metadata.isDownloadable)
            assertEquals("", blobs.metadata.fallbackSource)
            assertNull(page.next)
            assertEquals(HttpMethod.Get, mock.requests.single().method)
            assertEquals("1" to "30", paging(mock))
        }

    @Test
    fun `a later page follows its cursor and knows when more remain`() =
        runTest {
            val mock = server(PACKS, """{"count":70,"packs":{}}""")

            val page = valueOf(packsOf(mock).packs(Cursor("page=2")))

            assertEquals("2" to "30", paging(mock))
            assertEquals(Cursor("page=3"), page.next)
        }

    @Test
    fun `reads one pack`() =
        runTest {
            val mock = server(PACK, Fixtures.read("api/admin/emoji-pack.json"))

            val pack = valueOf(packsOf(mock).pack("blobs"))

            val metadata =
                AdminEmojiPackMetadata(
                    description = "Blob emoji",
                    license = "Apache 2.0",
                    homepage = "https://blobs.example",
                    fallbackSource = "https://blobs.example/blobs.zip",
                    isShared = true,
                    isDownloadable = true,
                )
            assertEquals(AdminEmojiPack("blobs", metadata, emojiCount = 32), pack)
            assertEquals(Triple(HttpMethod.Get, PACK, "blobs"), mock.requests.single().summary())
            assertEquals("1" to "30", paging(mock))
        }

    @Test
    fun `pages through a pack's emoji with their image addresses`() =
        runTest {
            val mock = server(PACK, Fixtures.read("api/admin/emoji-pack.json"))

            val page = valueOf(packsOf(mock).emoji("blobs", null))

            assertEquals(listOf("blob", "blobcat"), page.items.map { it.shortcode })
            assertEquals("cats/blobcat.gif", page.items.last().fileName)
            assertEquals("https://example.social/emoji/blobs/cats/blobcat.gif", page.items.last().url)
            assertEquals(Cursor("page=2"), page.next)
        }

    @Test
    fun `escapes a pack name with spaces in emoji addresses`() =
        runTest {
            val mock = server(PACK, """{"files":{"a":"a.png"},"files_count":1}""")

            val page = valueOf(packsOf(mock).emoji("my pack", null))

            assertEquals("https://example.social/emoji/my%20pack/a.png", page.items.single().url)
            assertNull(page.next)
        }

    @Test
    fun `creates a pack`() =
        runTest {
            val mock = server(PACK, """"ok"""")

            assertEquals(Outcome.Success(Unit), packsOf(mock).create("new"))
            assertEquals(Triple(HttpMethod.Post, PACK, "new"), mock.requests.single().summary())
        }

    @Test
    fun `an existing pack name is refused with the server's reason`() =
        runTest {
            val mock = server(PACK, """{"error":"Pack already exists"}""", HttpStatusCode.BadRequest)

            assertEquals(
                Outcome.Failure(SessionError.Server(400, "Pack already exists")),
                packsOf(mock).create("blobs"),
            )
        }

    @Test
    fun `saves metadata without its blank fields`() =
        runTest {
            val mock = server(PACK, """{"description":"Blobs","share-files":false}""")
            val metadata = AdminEmojiPackMetadata(description = " Blobs ", license = "", isShared = false)

            val kept = valueOf(packsOf(mock).updateMetadata("blobs", metadata))

            val request = mock.requests.single()
            assertEquals(Triple(HttpMethod.Patch, PACK, "blobs"), request.summary())
            assertEquals(
                """{"metadata":{"description":"Blobs","share-files":false}}""",
                assertIs<TextContent>(request.body).text,
            )
            assertEquals(AdminEmojiPackMetadata(description = "Blobs"), kept)
        }

    @Test
    fun `deletes a pack`() =
        runTest {
            val mock = server(PACK, """"ok"""")

            assertEquals(Outcome.Success(Unit), packsOf(mock).delete("blobs"))
            assertEquals(Triple(HttpMethod.Delete, PACK, "blobs"), mock.requests.single().summary())
        }

    @Test
    fun `a missing pack is not found`() =
        runTest {
            val mock = server(PACK, """{"error":"Pack blobs does not exist"}""", HttpStatusCode.NotFound)

            assertEquals(Outcome.Failure(SessionError.NotFound), packsOf(mock).delete("blobs"))
        }

    @Test
    fun `reloads the server's emoji`() =
        runTest {
            val mock = server(RELOAD, """"ok"""")

            assertEquals(Outcome.Success(Unit), packsOf(mock).reload())
            assertEquals(Triple(HttpMethod.Post, RELOAD, null), mock.requests.single().summary())
        }
}
