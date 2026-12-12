package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.admin.AdminApi
import zone.thewired.droid.core.protocol.session.DiscoveryApi
import zone.thewired.droid.core.protocol.session.FilterApi
import zone.thewired.droid.core.protocol.session.ListApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.ScrobbleApi
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.protocol.activitypub.ActivityPub
import zone.thewired.droid.protocol.activitypub.admin.ActivityPubAdmin
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class ActivityPubSessionTest {
    private val account = AccountKey(ActivityPub.ID, ServerAddress("example.social"), "1")
    private val capabilities = Capabilities(setOf(Capability.Polls))

    /** A session whose server answers every request with an error, so a stub that called it would show. */
    private val session: ActivityPubSession =
        HttpClient(MockEngine { respond(content = "", status = HttpStatusCode.BadGateway) }).let { http ->
            ActivityPubSession(
                account = account,
                capabilities = capabilities,
                api = ApiClient(http = http, server = account.server, token = "token", log = LogSink { _, _, _ -> }),
                http = http,
                token = "token",
            )
        }

    @Test
    fun `it keeps the account and its capabilities`() {
        assertSame(account, session.account)
        assertEquals(capabilities, session.capabilities)
    }

    @Test
    fun `listens go through the scrobble endpoints`() {
        val scrobbles: ScrobbleApi = session.scrobbles
        assertIs<ActivityPubScrobbles>(scrobbles)
    }

    @Test
    fun `content filters go through the filter endpoints`() {
        val filters: FilterApi = session.filters
        assertIs<ActivityPubFilters>(filters)
    }

    @Test
    fun `lists go through the lists endpoints`() {
        val lists: ListApi = session.lists
        assertIs<ActivityPubLists>(lists)
    }

    @Test
    fun `discovery goes through the discovery endpoints`() {
        val discovery: DiscoveryApi = session.discovery
        assertIs<ActivityPubDiscovery>(discovery)
    }

    @Test
    fun `administration goes through the family dispatcher`() {
        val admin: AdminApi = session.admin
        assertIs<ActivityPubAdmin>(admin)
    }

    @Test
    fun `the admin role fails while the server cannot be read`() =
        runTest {
            assertIs<Outcome.Failure>(session.admin.role())
        }

    @Test
    fun `chat functions are refused without the chat capability`() =
        runTest {
            val messages = session.directMessages
            val refused = Outcome.Failure(SessionError.Unsupported(capability = Capability.ChatMessages))
            assertEquals(refused, messages.chats(null))
            assertEquals(refused, messages.chatMessages("1", null))
            assertEquals(refused, messages.sendChatMessage("1", "hi"))
            assertEquals(refused, messages.openChat("1"))
        }

    @Test
    fun `conversations go to the server`() =
        runTest {
            val failure = Outcome.Failure(SessionError.Server(status = 502, message = "Bad Gateway"))
            assertEquals(failure, session.directMessages.conversations(null))
        }

    @Test
    fun `there are no live updates without the streaming capability`() =
        runTest {
            assertEquals(emptyList<StreamEvent>(), session.streaming.events().toList())
        }

    @Test
    fun `settings functions need the settings store`() =
        runTest {
            val missing = Outcome.Failure(SessionError.Unsupported(capability = Capability.SettingsStore))
            assertEquals(missing, session.settingsStore.read("wired"))
            assertEquals(missing, session.settingsStore.write("wired", "{}"))
        }
}
