package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.ConnectedPreferencesChange
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.mapping.wireName
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The Connected preferences calls of [ActivityPubDiscovery]. */
class ActivityPubDiscoveryPreferencesTest {
    /** A preferences answer read from the fixture [name]. */
    private fun fixture(name: String): MockAnswer = MockAnswer(Fixtures.read("api/$name.json"))

    /** A discovery on a server that answers preferences calls with [answer]. */
    private fun discovery(answer: MockAnswer): Pair<MockApi, ActivityPubDiscovery> {
        val server = MockApi(mapOf(PREFERENCES to answer))
        return server to ActivityPubDiscovery(server.client, Capabilities(setOf(Capability.ConnectedTimeline)))
    }

    /** The body sent when [change] is saved. */
    private suspend fun sentBody(change: ConnectedPreferencesChange): String {
        val (server, api) = discovery(fixture("connected-preferences"))
        assertIs<Outcome.Success<ConnectedPreferences>>(api.saveConnectedPreferences(change))
        val request = server.requests.single()
        assertEquals(HttpMethod.Put, request.method)
        assertEquals(PREFERENCES, server.path())
        return assertIs<TextContent>(request.body).text
    }

    @Test
    fun `reads the reader's Connected preferences`() =
        runTest {
            val (server, api) = discovery(fixture("connected-preferences"))
            val expected = ConnectedPreferences(ConnectedConsent.Learning, true, listOf("en", "ja"))
            assertEquals(Outcome.Success(expected), api.connectedPreferences())
            assertEquals(HttpMethod.Get, server.requests.single().method)
            assertEquals(PREFERENCES, server.path())
        }

    @Test
    fun `a reader who never chose has no consent`() =
        runTest {
            val (_, api) = discovery(fixture("connected-preferences-unchosen"))
            val expected = ConnectedPreferences(null, false, listOf("de"))
            assertEquals(Outcome.Success(expected), api.connectedPreferences())
        }

    @Test
    fun `a consent word the app does not know counts as not chosen`() =
        runTest {
            val (_, api) = discovery(MockAnswer("""{"consent":"psychic"}"""))
            val preferences = assertIs<Outcome.Success<ConnectedPreferences>>(api.connectedPreferences()).value
            assertNull(preferences.consent)
            assertEquals(ConnectedPreferences(null, true, emptyList()), preferences)
        }

    @Test
    fun `saving only the consent sends only the consent`() =
        runTest {
            val change = ConnectedPreferencesChange(consent = ConnectedConsent.Device)
            assertEquals("""{"consent":"device"}""", sentBody(change))
        }

    @Test
    fun `saving the languages sends only the language filter's languages`() =
        runTest {
            val change = ConnectedPreferencesChange(languages = listOf("en", "fr"))
            assertEquals("""{"language_filter":{"languages":["en","fr"]}}""", sentBody(change))
        }

    @Test
    fun `saving the filter switch and the languages sends both`() =
        runTest {
            val change = ConnectedPreferencesChange(isLanguageFilterOn = false, languages = emptyList())
            assertEquals("""{"language_filter":{"enabled":false,"languages":[]}}""", sentBody(change))
        }

    @Test
    fun `every consent has its wire word`() {
        assertEquals(listOf("off", "connected", "learning", "device"), ConnectedConsent.entries.map { it.wireName() })
    }

    @Test
    fun `a refused save is a failure`() =
        runTest {
            val message = "consent must be off, connected, learning or device"
            val answer = MockAnswer(body = """{"error":"$message"}""", status = HttpStatusCode.UnprocessableEntity)
            val (_, api) = discovery(answer)
            val expected = SessionError.Server(status = 422, message = message)
            assertEquals(Outcome.Failure(expected), api.saveConnectedPreferences(ConnectedPreferencesChange()))
        }

    @Test
    fun `servers without the Connected timeline have no preferences`() =
        runTest {
            val server = MockApi(emptyMap())
            val api = ActivityPubDiscovery(server.client, Capabilities.NONE)
            val noConnected = Outcome.Failure(SessionError.Unsupported(capability = Capability.ConnectedTimeline))
            assertEquals(noConnected, api.connectedPreferences())
            assertEquals(noConnected, api.saveConnectedPreferences(ConnectedPreferencesChange()))
            assertTrue(server.requests.isEmpty())
        }

    private companion object {
        /** The path of the preferences endpoint. */
        const val PREFERENCES = "/api/v1/wired/timelines/connected/preferences"
    }
}
