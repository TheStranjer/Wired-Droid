package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ActivityPubEmojisTest {
    private val path = "/api/v1/custom_emojis"

    private val remotePath = "/api/v1/wired/remote_emojis"
    private val remoteBody = Fixtures.read("api/remote_emojis_wired.json")

    private fun emojis(answer: MockAnswer): Pair<MockApi, ActivityPubEmojis> {
        val mock = MockApi(mapOf(path to answer))
        return mock to ActivityPubEmojis(api = mock.client, capabilities = Capabilities.NONE)
    }

    private fun remoteEmojis(answer: MockAnswer): Pair<MockApi, ActivityPubEmojis> {
        val mock = MockApi(mapOf(remotePath to answer))
        val capabilities = Capabilities(setOf(Capability.RemoteEmojis))
        return mock to ActivityPubEmojis(api = mock.client, capabilities = capabilities)
    }

    private fun fixture(name: String): MockAnswer = MockAnswer(body = Fixtures.read("api/custom_emojis_$name.json"))

    @Test
    fun `maps the remote list with each emoji's domain`() =
        runTest {
            val (mock, api) = remoteEmojis(MockAnswer(body = remoteBody))
            val expected =
                listOf("blobcat" to "misskey.test", "foxtan" to "pleroma.test").map { (shortcode, domain) ->
                    CustomEmoji(
                        shortcode = shortcode,
                        url = "https://$domain/emoji/$shortcode.png",
                        domain = domain,
                    )
                }

            assertEquals(
                Outcome.Success(Page(items = expected, next = null, previous = null)),
                api.remoteEmojis(null),
            )
            assertEquals(remotePath, mock.path())
        }

    @Test
    fun `asks for the largest page`() =
        runTest {
            val (mock, api) = remoteEmojis(MockAnswer(body = remoteBody))

            val _ = api.remoteEmojis(null)

            assertEquals("200", mock.parameters()["limit"])
            assertNull(mock.parameters()["max_id"])
        }

    @Test
    fun `asks for the largest page and follows the cursor`() =
        runTest {
            val (mock, api) = remoteEmojis(MockAnswer(body = remoteBody))

            val _ = api.remoteEmojis(Cursor("max_id=100"))

            assertEquals("200", mock.parameters()["limit"])
            assertEquals("100", mock.parameters()["max_id"])
        }

    @Test
    fun `reads the next cursor from the Link header`() =
        runTest {
            val link = """<https://example.social$remotePath?max_id=100>; rel="next""""
            val (_, api) = remoteEmojis(MockAnswer(body = remoteBody, link = link))

            val page = assertIs<Outcome.Success<Page<CustomEmoji>>>(api.remoteEmojis(null)).value

            assertEquals(Cursor("max_id=100"), page.next)
        }

    @Test
    fun `a failure stays a failure`() =
        runTest {
            val (_, api) = remoteEmojis(MockAnswer(body = "", status = HttpStatusCode.NotFound))

            assertEquals(Outcome.Failure(SessionError.NotFound), api.remoteEmojis(null))
        }

    @Test
    fun `a server without remote emoji is not asked for them`() =
        runTest {
            val (mock, api) = emojis(MockAnswer(body = remoteBody))

            assertEquals(
                Outcome.Failure(SessionError.Unsupported(capability = Capability.RemoteEmojis)),
                api.remoteEmojis(null),
            )
            assertTrue(mock.requests.isEmpty())
        }

    @Test
    fun `maps the Wired list`() =
        runTest {
            val (mock, api) = emojis(fixture("wired"))
            val expected =
                CustomEmoji(
                    shortcode = "wiredcat",
                    url = "https://wired1.test/emoji/wired/wiredcat.png",
                    category = "wired",
                    isVisibleInPicker = true,
                )

            assertEquals(Outcome.Success(listOf(expected)), api.customEmojis())
            assertEquals(path, mock.path())
        }

    @Test
    fun `maps the Pleroma list in the server's order`() =
        runTest {
            val (_, api) = emojis(fixture("pleroma"))
            val expected =
                listOf("blob-cat", "blob-dog").map { shortcode ->
                    CustomEmoji(
                        shortcode = shortcode,
                        url = "https://pleroma.test/emoji/blobs/$shortcode.png",
                        category = "pack:blobs",
                        isVisibleInPicker = true,
                    )
                }

            assertEquals(Outcome.Success(expected), api.customEmojis())
        }

    @Test
    fun `maps the Mastodon list without categories`() =
        runTest {
            val (_, api) = emojis(fixture("mastodon"))
            val base = "https://mastodon.test/system/custom_emojis/images"
            val expected =
                listOf(
                    CustomEmoji(shortcode = "mastofox", url = "$base/mastofox.png"),
                    CustomEmoji(shortcode = "mastohidden", url = "$base/mastohidden.png", isVisibleInPicker = false),
                    CustomEmoji(shortcode = "mastoowl", url = "$base/mastoowl.png"),
                )

            assertEquals(Outcome.Success(expected), api.customEmojis())
        }

    @Test
    fun `a server error is a failure`() =
        runTest {
            val (_, api) = emojis(MockAnswer(body = "", status = HttpStatusCode.InternalServerError))

            assertEquals(Outcome.Failure(SessionError.Server(500, "Internal Server Error")), api.customEmojis())
        }
}
