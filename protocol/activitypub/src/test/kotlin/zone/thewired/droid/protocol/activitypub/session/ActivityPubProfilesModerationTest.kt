package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals

class ActivityPubProfilesModerationTest {
    private val accountId = "109301234567890456"
    private val accountPath = "/api/v1/accounts/$accountId"
    private val stranger =
        Relationship(
            accountId = accountId,
            isFollowing = false,
            isFollowedBy = false,
            isRequested = false,
            isBlocking = false,
            isMuting = false,
        )

    private fun profiles(vararg answers: Pair<String, MockAnswer>): Pair<MockApi, ActivityPubProfiles> {
        val mock = MockApi(answers.toMap())
        return mock to ActivityPubProfiles(api = mock.client, account = mock.account)
    }

    /** The server's relationship answer with [flag] (`muting` or `blocking`) set to [value]. */
    private fun answer(
        flag: String,
        value: Boolean,
    ): MockAnswer = MockAnswer(body = """{"id":"$accountId","following":false,"followed_by":false,"$flag":$value}""")

    @Test
    fun `setMuting true posts to mute`() =
        runTest {
            val (mock, profiles) = profiles("$accountPath/mute" to answer(flag = "muting", value = true))
            assertEquals(Outcome.Success(stranger.copy(isMuting = true)), profiles.setMuting(accountId, mute = true))
            val request = mock.requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("$accountPath/mute", request.url.encodedPath)
        }

    @Test
    fun `setMuting false posts to unmute`() =
        runTest {
            val (mock, profiles) = profiles("$accountPath/unmute" to answer(flag = "muting", value = false))
            assertEquals(Outcome.Success(stranger), profiles.setMuting(accountId, mute = false))
            assertEquals(HttpMethod.Post, mock.requests.single().method)
            assertEquals("$accountPath/unmute", mock.path())
        }

    @Test
    fun `setBlocking true posts to block`() =
        runTest {
            val (mock, profiles) = profiles("$accountPath/block" to answer(flag = "blocking", value = true))
            assertEquals(
                Outcome.Success(stranger.copy(isBlocking = true)),
                profiles.setBlocking(accountId, block = true),
            )
            assertEquals(HttpMethod.Post, mock.requests.single().method)
            assertEquals("$accountPath/block", mock.path())
        }

    @Test
    fun `setBlocking false posts to unblock`() =
        runTest {
            val (mock, profiles) = profiles("$accountPath/unblock" to answer(flag = "blocking", value = false))
            assertEquals(Outcome.Success(stranger), profiles.setBlocking(accountId, block = false))
            assertEquals(HttpMethod.Post, mock.requests.single().method)
            assertEquals("$accountPath/unblock", mock.path())
        }

    @Test
    fun `muting passes a failure through`() =
        runTest {
            val failing = MockAnswer(body = "", status = HttpStatusCode.NotFound)
            val (_, profiles) = profiles("$accountPath/mute" to failing)
            assertEquals(Outcome.Failure(SessionError.NotFound), profiles.setMuting(accountId, mute = true))
        }

    @Test
    fun `blocking passes a failure through`() =
        runTest {
            val failing = MockAnswer(body = "", status = HttpStatusCode.Unauthorized)
            val (_, profiles) = profiles("$accountPath/block" to failing)
            assertEquals(Outcome.Failure(SessionError.Unauthorized), profiles.setBlocking(accountId, block = true))
        }
}
