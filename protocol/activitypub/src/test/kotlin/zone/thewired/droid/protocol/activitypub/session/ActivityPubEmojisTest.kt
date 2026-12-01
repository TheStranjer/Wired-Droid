package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals

class ActivityPubEmojisTest {
    private val path = "/api/v1/custom_emojis"

    private fun emojis(answer: MockAnswer): Pair<MockApi, ActivityPubEmojis> {
        val mock = MockApi(mapOf(path to answer))
        return mock to ActivityPubEmojis(api = mock.client)
    }

    private fun fixture(name: String): MockAnswer = MockAnswer(body = Fixtures.read("api/custom_emojis_$name.json"))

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
                        url = "https://pleroma.test/emoji/fedlab/$shortcode.png",
                        category = "pack:fedlab",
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
