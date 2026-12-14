package zone.thewired.droid.protocol.activitypub.oauth

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.forms.FormDataContent
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.Url
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.signin.AdminAccess
import zone.thewired.droid.core.protocol.signin.SignInAccess
import zone.thewired.droid.core.protocol.signin.SignInStart
import zone.thewired.droid.core.protocol.signin.SignInState
import zone.thewired.droid.core.protocol.signin.SignedIn
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.ActivityPub
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.mapping.toAuthor
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OAuthSignInFlowTest {
    /** A random source whose bytes are always 0, 1, 2, ..., so the verifier, challenge and state are known. */
    private class PatternRandom : SecureRandom() {
        override fun nextBytes(bytes: ByteArray) {
            for (index in bytes.indices) bytes[index] = index.toByte()
        }
    }

    /** What the fake server answers for one path: a status and a body, or a broken connection. */
    private data class Reply(
        val body: String = "",
        val status: HttpStatusCode = HttpStatusCode.OK,
        val error: IOException? = null,
    )

    private val server = ServerAddress("x.test")
    private val redirect = "https://app.test/callback"
    private val requests = mutableListOf<HttpRequestData>()

    private val appJson = """{"client_id":"cid","client_secret":"csecret"}"""
    private val tokenJson = """{"access_token":"tok","token_type":"Bearer","scope":"read"}"""
    private val accountJson = Fixtures.read("api/account.json")

    private fun flow(replies: Map<String, Reply>): OAuthSignInFlow {
        val engine =
            MockEngine { request ->
                requests += request
                val reply = replies[request.url.encodedPath] ?: Reply(status = HttpStatusCode.NotFound)
                reply.error?.let { throw it }
                respond(
                    content = reply.body,
                    status = reply.status,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
            }
        return OAuthSignInFlow(HttpClient(engine), PatternRandom())
    }

    private fun happy(): Map<String, Reply> =
        mapOf(
            APPS to Reply(appJson),
            TOKEN to Reply(tokenJson),
            VERIFY to Reply(accountJson),
        )

    private fun stored(redirectUri: String = redirect): SignInState =
        SignInState(
            protocol = ActivityPub.ID,
            server = server,
            redirectUri = redirectUri,
            values =
                mapOf(
                    "client_id" to "cid",
                    "client_secret" to "csecret",
                    "code_verifier" to "verifier",
                    "state" to "state-1",
                ),
        )

    private fun unpadded(bytes: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

    private fun Parameters.asMap(): Map<String, List<String>> = names().associateWith { getAll(it).orEmpty() }

    private fun formOf(request: HttpRequestData): Map<String, List<String>> {
        val body: OutgoingContent = request.body
        return (body as FormDataContent).formData.asMap()
    }

    private suspend fun finishWith(
        callback: String,
        replies: Map<String, Reply> = happy(),
    ): Outcome<SignedIn> = flow(replies).finish(stored(), callback)

    private fun <T> Outcome<T>.success(): T = (this as Outcome.Success<T>).value

    private fun assertFailure(
        expected: SessionError,
        actual: Outcome<*>,
    ) = assertEquals(Outcome.Failure(expected), actual)

    @Test
    fun `start registers the app and builds the authorize url`() =
        runTest {
            val verifier = unpadded(ByteArray(32) { it.toByte() })
            val state = unpadded(ByteArray(16) { it.toByte() })
            val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
            val challenge = unpadded(digest)

            val start = flow(happy()).start(server, redirect).success()

            val expectedForm =
                mapOf(
                    "client_name" to listOf("Wired Droid"),
                    "redirect_uris" to listOf(redirect),
                    "scopes" to listOf("read write follow push admin:read admin:write"),
                    "website" to listOf("https://github.com/TheStranjer/Wired-Droid"),
                )
            assertEquals(expectedForm, formOf(requests.single()))
            assertEquals("https://x.test/api/v1/apps", requests.single().url.toString())

            val url = Url(start.authorizeUrl)
            val prefix = "https://x.test/oauth/authorize?response_type=code&client_id=cid&redirect_uri="
            assertTrue(start.authorizeUrl.startsWith(prefix))
            assertEquals("/oauth/authorize", url.encodedPath)
            val expectedQuery =
                mapOf(
                    "response_type" to listOf("code"),
                    "client_id" to listOf("cid"),
                    "redirect_uri" to listOf(redirect),
                    "scope" to listOf("read write follow push"),
                    "state" to listOf(state),
                    "code_challenge" to listOf(challenge),
                    "code_challenge_method" to listOf("S256"),
                )
            assertEquals(expectedQuery, url.parameters.asMap())
            assertFalse(start.authorizeUrl.contains("csecret"))

            val expectedState =
                SignInState(
                    protocol = ActivityPub.ID,
                    server = server,
                    redirectUri = redirect,
                    values =
                        mapOf(
                            "client_id" to "cid",
                            "client_secret" to "csecret",
                            "code_verifier" to verifier,
                            "state" to state,
                            "scope" to "read write follow push",
                        ),
                )
            assertEquals(expectedState, start.state)
        }

    @Test
    fun `finish trades the code for a token and reads the account`() =
        runTest {
            val outcome = finishWith("$redirect?code=the-code&state=state-1")

            val entity = ApiJson.decodeFromString<AccountEntity>(accountJson)
            val expected =
                SignedIn(
                    account = AccountKey(ActivityPub.ID, server, "109301234567890123"),
                    author = entity.toAuthor("x.test"),
                    token = "tok",
                    clientCredentials = appJson,
                    adminAccess = AdminAccess.NotGranted,
                )
            assertEquals(Outcome.Success(expected), outcome)

            val (tokenRequest, verifyRequest) = requests
            assertEquals("https://x.test/oauth/token", tokenRequest.url.toString())
            val expectedForm =
                mapOf(
                    "grant_type" to listOf("authorization_code"),
                    "code" to listOf("the-code"),
                    "client_id" to listOf("cid"),
                    "client_secret" to listOf("csecret"),
                    "redirect_uri" to listOf(redirect),
                    "code_verifier" to listOf("verifier"),
                    "scope" to listOf("read write follow push"),
                )
            assertEquals(expectedForm, formOf(tokenRequest))
            assertEquals("https://x.test/api/v1/accounts/verify_credentials", verifyRequest.url.toString())
            assertEquals("Bearer tok", verifyRequest.headers[HttpHeaders.Authorization])
        }

    @Test
    fun `a full sign-in works with the state start produced`() =
        runTest {
            val sut = flow(happy())
            val start = sut.start(server, redirect).success()
            val state = start.state.values.getValue("state")
            val outcome = sut.finish(start.state, "$redirect?code=c&state=$state")
            assertEquals("tok", outcome.success().token)
        }

    private suspend fun adminSignIn(token: String): SignedIn {
        val sut = flow(happy() + (TOKEN to Reply(token)))
        val start = sut.start(server, redirect, SignInAccess.Admin).success()
        val state = start.state.values.getValue("state")
        assertEquals(ADMIN_SCOPES, Url(start.authorizeUrl).parameters["scope"])
        return sut.finish(start.state, "$redirect?code=c&state=$state").success()
    }

    @Test
    fun `an admin sign-in asks for the admin scopes and records that they were granted`() =
        runTest {
            val signedIn = adminSignIn("""{"access_token":"tok","scope":"$ADMIN_SCOPES"}""")

            assertEquals(AdminAccess.Granted, signedIn.adminAccess)
            val tokenRequest = requests.single { it.url.encodedPath == TOKEN }
            assertEquals(listOf(ADMIN_SCOPES), formOf(tokenRequest)["scope"])
        }

    @Test
    fun `an admin sign-in records what the token answer says was granted`() =
        runTest {
            val standard = adminSignIn("""{"access_token":"tok","scope":"read write follow push"}""")
            val silent = adminSignIn("""{"access_token":"tok"}""")

            assertEquals(AdminAccess.NotGranted, standard.adminAccess)
            assertEquals(AdminAccess.Unknown, silent.adminAccess)
        }

    private fun assertStarted(actual: Outcome<SignInStart>) = assertTrue(actual is Outcome.Success)

    private fun appPosts(): Int = requests.count { it.url.encodedPath == APPS }

    private fun clientIdOf(start: SignInStart): String? = Url(start.authorizeUrl).parameters["client_id"]

    @Test
    fun `starting twice for the same server and redirect registers once`() =
        runTest {
            val sut = flow(happy())
            val first = sut.start(server, redirect).success()
            val second = sut.start(server, redirect).success()
            assertEquals(1, appPosts())
            assertEquals("cid", clientIdOf(first))
            assertEquals(clientIdOf(first), clientIdOf(second))
            assertEquals(first.state.values["client_secret"], second.state.values["client_secret"])
        }

    @Test
    fun `starting for another server or redirect registers again`() =
        runTest {
            val sut = flow(happy())
            assertStarted(sut.start(server, redirect))
            assertStarted(sut.start(ServerAddress("y.test"), redirect))
            assertStarted(sut.start(server, "https://app.test/other"))
            assertEquals(3, appPosts())
        }

    @Test
    fun `a failed registration is not cached`() =
        runTest {
            val sut = flow(happy() - APPS)
            assertFailure(SessionError.Server(status = 404, message = ""), sut.start(server, redirect))
            assertFailure(SessionError.Server(status = 404, message = ""), sut.start(server, redirect))
            assertEquals(2, appPosts())
        }

    @Test
    fun `a rejected client drops the registration`() =
        runTest {
            val replies =
                happy() +
                    (TOKEN to Reply(body = """{"error":"invalid_client"}""", status = HttpStatusCode.Unauthorized))
            val sut = flow(replies)
            val start = sut.start(server, redirect).success()
            val state = start.state.values.getValue("state")
            assertFailure(SessionError.Unauthorized, sut.finish(start.state, "$redirect?code=c&state=$state"))
            assertStarted(sut.start(server, redirect))
            assertEquals(2, appPosts())
        }

    @Test
    fun `a state mismatch keeps the registration`() =
        runTest {
            val sut = flow(happy())
            val start = sut.start(server, redirect).success()
            assertFailure(SessionError.Unauthorized, sut.finish(start.state, "$redirect?code=c&state=other"))
            assertStarted(sut.start(server, redirect))
            assertEquals(1, appPosts())
        }

    @Test
    fun `a state mismatch is unauthorized and sends nothing`() =
        runTest {
            assertFailure(SessionError.Unauthorized, finishWith("$redirect?code=c&state=other"))
            assertTrue(requests.isEmpty())
        }

    @Test
    fun `a callback without a state is unauthorized`() =
        runTest {
            assertFailure(SessionError.Unauthorized, finishWith("$redirect?code=c"))
        }

    @Test
    fun `a sign-in stored without a state is unauthorized`() =
        runTest {
            val state = stored().copy(values = emptyMap())
            assertFailure(SessionError.Unauthorized, flow(happy()).finish(state, "$redirect?code=c"))
        }

    @Test
    fun `the user denying access is unauthorized`() =
        runTest {
            assertFailure(
                SessionError.Unauthorized,
                finishWith("$redirect?error=access_denied&state=state-1"),
            )
            assertTrue(requests.isEmpty())
        }

    @Test
    fun `a callback without a code is unauthorized`() =
        runTest {
            assertFailure(SessionError.Unauthorized, finishWith("$redirect?state=state-1"))
            assertFailure(SessionError.Unauthorized, finishWith("$redirect?code=&state=state-1"))
        }

    @Test
    fun `a callback to another redirect is unauthorized`() =
        runTest {
            assertFailure(
                SessionError.Unauthorized,
                finishWith("https://evil.test/callback?code=c&state=state-1"),
            )
            assertTrue(requests.isEmpty())
        }

    @Test
    fun `a refused token request is unauthorized`() =
        runTest {
            val replies = happy() + (TOKEN to Reply(body = "no", status = HttpStatusCode.Unauthorized))
            assertFailure(SessionError.Unauthorized, finishWith("$redirect?code=c&state=state-1", replies))
        }

    @Test
    fun `a forbidden account read is forbidden`() =
        runTest {
            val replies = happy() + (VERIFY to Reply(body = "no", status = HttpStatusCode.Forbidden))
            assertFailure(SessionError.Forbidden, finishWith("$redirect?code=c&state=state-1", replies))
        }

    @Test
    fun `a server error on the account read keeps a truncated message`() =
        runTest {
            val body = "x".repeat(300)
            val replies = happy() + (VERIFY to Reply(body = body, status = HttpStatusCode.InternalServerError))
            val outcome = finishWith("$redirect?code=c&state=state-1", replies)
            assertFailure(SessionError.Server(status = 500, message = "x".repeat(200)), outcome)
        }

    @Test
    fun `a network error on the apps call is a network failure`() =
        runTest {
            val replies = mapOf(APPS to Reply(error = IOException("connection refused")))
            val outcome = flow(replies).start(server, redirect)
            assertFailure(SessionError.Network("connection refused"), outcome)
        }

    @Test
    fun `an unreadable apps answer is a server failure`() =
        runTest {
            val outcome = flow(mapOf(APPS to Reply("<html>"))).start(server, redirect)
            assertFailure(SessionError.Server(status = 200, message = "unreadable answer"), outcome)
        }

    @Test
    fun `an unreadable token answer is a server failure`() =
        runTest {
            val replies = happy() + (TOKEN to Reply("""{"token_type":"Bearer"}"""))
            val outcome = finishWith("$redirect?code=c&state=state-1", replies)
            assertFailure(SessionError.Server(status = 200, message = "unreadable answer"), outcome)
        }

    @Test
    fun `an account id that cannot be a key is a server failure`() =
        runTest {
            val replies = happy() + (VERIFY to Reply("""{"id":"","username":"ada","acct":"ada"}"""))
            val outcome = finishWith("$redirect?code=c&state=state-1", replies)
            assertFailure(SessionError.Server(status = 200, message = "unreadable answer"), outcome)
        }

    @Test
    fun `a sign-in stored without client credentials hands out none`() =
        runTest {
            val sut = flow(happy())
            val start = sut.start(server, redirect).success()
            val state = start.state.copy(values = start.state.values - "client_secret")
            val callback = "$redirect?code=c&state=${state.values.getValue("state")}"

            val signedIn = sut.finish(state, callback).success()

            assertNull(signedIn.clientCredentials)
        }

    @Test
    fun `revoke posts the token and the app's credentials`() =
        runTest {
            val outcome = flow(mapOf(REVOKE to Reply("{}"))).revoke(server, "tok", appJson)

            assertEquals(Outcome.Success(Unit), outcome)
            val request = requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("https://x.test/oauth/revoke", request.url.toString())
            val expectedForm =
                mapOf(
                    "token" to listOf("tok"),
                    "client_id" to listOf("cid"),
                    "client_secret" to listOf("csecret"),
                )
            assertEquals(expectedForm, formOf(request))
        }

    @Test
    fun `revoke without credentials sends the token alone`() =
        runTest {
            val outcome = flow(mapOf(REVOKE to Reply("{}"))).revoke(server, "tok", null)

            assertEquals(Outcome.Success(Unit), outcome)
            assertEquals(mapOf("token" to listOf("tok")), formOf(requests.single()))
        }

    @Test
    fun `revoke with unreadable credentials sends the token alone`() =
        runTest {
            val outcome = flow(mapOf(REVOKE to Reply("{}"))).revoke(server, "tok", "not json")

            assertEquals(Outcome.Success(Unit), outcome)
            assertEquals(mapOf("token" to listOf("tok")), formOf(requests.single()))
        }

    @Test
    fun `a refused revoke passes the failure through`() =
        runTest {
            val body = """{"error":"unauthorized_client"}"""
            val replies = mapOf(REVOKE to Reply(status = HttpStatusCode.BadRequest, body = body))

            val outcome = flow(replies).revoke(server, "tok", appJson)

            assertFailure(SessionError.Server(status = 400, message = body), outcome)
        }

    private companion object {
        const val ADMIN_SCOPES = "read write follow push admin:read admin:write"
        const val APPS = "/api/v1/apps"
        const val TOKEN = "/oauth/token"
        const val REVOKE = "/oauth/revoke"
        const val VERIFY = "/api/v1/accounts/verify_credentials"
    }
}
