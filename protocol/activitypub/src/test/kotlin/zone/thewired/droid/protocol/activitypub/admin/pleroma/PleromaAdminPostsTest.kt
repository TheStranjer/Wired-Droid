package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The path of the moderated post on the server. */
private const val STATUS = "/api/v1/pleroma/admin/statuses/50"

class PleromaAdminPostsTest {
    /** A server that answers the moderated post. */
    private fun server() = MockApi(mapOf(STATUS to MockAnswer(Fixtures.read("api/admin/status-moderated.json"))))

    /** The post moderation of the server [mock]. */
    private fun postsOf(mock: MockApi) = PleromaAdminPosts(api = mock.client, localHost = "example.social")

    /** The JSON text this request sent. */
    private fun HttpRequestData.text(): String = assertIs<TextContent>(body).text

    @Test
    fun `marks a post sensitive`() =
        runTest {
            val mock = server()

            val post = assertIs<Outcome.Success<Post>>(postsOf(mock).setSensitive("50", true)).value

            assertEquals(HttpMethod.Put, mock.requests.single().method)
            assertEquals(STATUS, mock.path())
            assertEquals("""{"sensitive":true}""", mock.requests.single().text())
            assertTrue(post.isSensitive)
            assertEquals(Visibility.Unlisted, post.visibility)
        }

    @Test
    fun `unmarks a post`() =
        runTest {
            val mock = server()

            assertIs<Outcome.Success<Post>>(postsOf(mock).setSensitive("50", false))

            assertEquals("""{"sensitive":false}""", mock.requests.single().text())
        }

    @Test
    fun `narrows a post's visibility`() =
        runTest {
            val names =
                mapOf(
                    Visibility.Unlisted to "unlisted",
                    Visibility.FollowersOnly to "private",
                    Visibility.Public to "public",
                )

            names.forEach { (visibility, name) ->
                val mock = server()

                assertIs<Outcome.Success<Post>>(postsOf(mock).setVisibility("50", visibility))

                assertEquals(HttpMethod.Put, mock.requests.single().method)
                assertEquals("""{"visibility":"$name"}""", mock.requests.single().text())
            }
        }

    @Test
    fun `direct and local-only cannot be set`() =
        runTest {
            val mock = server()

            assertEquals(UNSUPPORTED, postsOf(mock).setVisibility("50", Visibility.Direct))
            assertEquals(UNSUPPORTED, postsOf(mock).setVisibility("50", Visibility.LocalOnly))
            assertTrue(mock.requests.isEmpty())
        }

    @Test
    fun `deletes a post`() =
        runTest {
            val mock = MockApi(mapOf(STATUS to MockAnswer("{}")))

            assertEquals(Outcome.Success(Unit), postsOf(mock).delete("50"))
            assertEquals(HttpMethod.Delete, mock.requests.single().method)
            assertEquals(STATUS, mock.path())
        }

    @Test
    fun `a refused change fails`() =
        runTest {
            val mock = MockApi(mapOf(STATUS to MockAnswer("{}", HttpStatusCode.Forbidden)))

            assertEquals(Outcome.Failure(SessionError.Forbidden), postsOf(mock).setSensitive("50", true))
        }
}
