package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.EditableProfile
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostingDefaults
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ActivityPubProfilesPreferencesTest {
    private val saved = MockAnswer(body = Fixtures.read("api/verify-credentials.json"))

    private fun profiles(vararg answers: Pair<String, MockAnswer>): Pair<MockApi, ActivityPubProfiles> {
        val mock = MockApi(answers.toMap())
        return mock to ActivityPubProfiles(api = mock.client, account = mock.account)
    }

    @Test
    fun `updatePostingDefaults patches the source privacy and sensitivity`() =
        runTest {
            val (mock, profiles) = profiles(UPDATE_PATH to saved)
            val defaults = PostingDefaults(Visibility.FollowersOnly, isSensitive = true)
            assertEquals(Outcome.Success(Unit), profiles.updatePostingDefaults(defaults))
            val request = mock.requests.single()
            assertEquals(HttpMethod.Patch, request.method)
            assertEquals(UPDATE_PATH, request.url.encodedPath)
            val text = bodyText(request)
            assertEquals(listOf("source[privacy]", "source[sensitive]"), partNames(text))
            assertTrue(text.contains("private"), text)
            assertTrue(text.contains("true"), text)
        }

    @Test
    fun `updatePostingDefaults sends each visibility by its wire name`() =
        runTest {
            mapOf(Visibility.Unlisted to "unlisted", Visibility.Direct to "direct").forEach { (visibility, name) ->
                val (mock, profiles) = profiles(UPDATE_PATH to saved)
                val defaults = PostingDefaults(visibility, isSensitive = false)
                assertEquals(Outcome.Success(Unit), profiles.updatePostingDefaults(defaults))
                val text = bodyText(mock.requests.single())
                assertTrue(text.contains(name), text)
            }
        }

    @Test
    fun `updatePostingDefaults passes a failure through`() =
        runTest {
            val failing =
                MockAnswer(body = """{"error": "Validation failed"}""", status = HttpStatusCode.UnprocessableEntity)
            val (_, profiles) = profiles(UPDATE_PATH to failing)
            val defaults = PostingDefaults(Visibility.Public, isSensitive = false)
            assertEquals(
                Outcome.Failure(SessionError.Server(422, "Validation failed")),
                profiles.updatePostingDefaults(defaults),
            )
        }

    @Test
    fun `editableProfile reads a sensitive default`() =
        runTest {
            val body =
                Fixtures
                    .read("api/verify-credentials.json")
                    .replace(""""sensitive": false""", """"sensitive": true""")
            val (_, profiles) = profiles(VERIFY_PATH to MockAnswer(body = body))
            val profile = assertIs<Outcome.Success<EditableProfile>>(profiles.editableProfile()).value
            assertEquals(true, profile.isSensitiveByDefault)
        }

    private suspend fun bodyText(request: HttpRequestData): String =
        request.body
            .toByteArray()
            .toString(Charsets.ISO_8859_1)
            .replace("\"", "")

    private fun partNames(text: String): List<String> =
        Regex("""(?<=[ ;])name=([^\r\n;]+)""").findAll(text).map { it.groupValues[1] }.toList()

    private companion object {
        const val VERIFY_PATH = "/api/v1/accounts/verify_credentials"
        const val UPDATE_PATH = "/api/v1/accounts/update_credentials"
    }
}
