package zone.thewired.droid.di

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.pluginOrNull
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.BuildConfig
import zone.thewired.droid.core.data.AccountAuthState
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.protocol.activitypub.ActivityPub
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

class ProtocolModuleTest {
    @Test
    fun `registers the activitypub protocol`() {
        val http = ProtocolModule.httpClient(ProtocolModule.okHttpClient())
        val adapter = ProtocolModule.activityPub(http, LogSink { _, _, _ -> }, authState())
        val registry = ProtocolModule.registry(setOf(adapter))
        assertEquals(setOf(ActivityPub.ID), registry.ids)
        http.close()
    }

    @Test
    fun `installs the websockets plugin for live streams`() {
        val http = ProtocolModule.httpClient(ProtocolModule.okHttpClient())
        assertNotNull(http.pluginOrNull(WebSockets))
        http.close()
    }

    @Test
    fun `builds the adapter with the app's log sink`() {
        val http = ProtocolModule.httpClient(ProtocolModule.okHttpClient())
        val adapter = ProtocolModule.activityPub(http, LogSink { _, _, _ -> }, authState())
        val account = AccountKey(ActivityPub.ID, ServerAddress("example.social"), "1")
        assertEquals(account, adapter.openSession(account, "token", Capabilities.NONE).account)
        http.close()
    }

    @Test
    fun `reports refused credentials to the auth state`() =
        runTest {
            val http = HttpClient(MockEngine { respond("", HttpStatusCode.Unauthorized) })
            val authState = authState()
            val adapter = ProtocolModule.activityPub(http, LogSink { _, _, _ -> }, authState)
            val account = AccountKey(ActivityPub.ID, ServerAddress("example.social"), "1")
            val session = adapter.openSession(account, "token", Capabilities.NONE)
            assertEquals(Outcome.Failure(SessionError.Unauthorized), session.notifications.unreadCount())
            assertEquals(setOf(account), authState.needsSignIn.value)
            http.close()
        }

    /** A fresh auth state that keeps no log. */
    private fun authState(): AccountAuthState = AccountAuthState(LogSink { _, _, _ -> })

    @Test
    fun `resolves dev hosts through the shared okhttp client`() {
        val client = ProtocolModule.okHttpClient()
        assertEquals(
            DevServerDns(BuildConfig.DEV_SERVER_ADDRESS).lookup("wired1.test"),
            client.dns.lookup("wired1.test"),
        )
    }

    @Test
    fun `gives the shared client timeouts for a slow link`() {
        val client = ProtocolModule.okHttpClient()
        assertEquals(15_000, client.connectTimeoutMillis)
        assertEquals(60_000, client.readTimeoutMillis)
        assertEquals(120_000, client.writeTimeoutMillis)
        assertEquals(0, client.callTimeoutMillis)
    }

    @Test
    fun `builds the engine with the dev dns on the first request`() =
        runTest {
            val http = ProtocolModule.httpClient(ProtocolModule.okHttpClient())
            assertFailsWith<IOException> { http.get("http://localhost:1/") }
            http.close()
        }
}
