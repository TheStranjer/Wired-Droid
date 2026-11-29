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
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostDraft
import zone.thewired.droid.core.protocol.session.PushSubscription
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.protocol.activitypub.ActivityPub
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ActivityPubSessionTest {
    private val account = AccountKey(ActivityPub.ID, ServerAddress("example.social"), "1")
    private val capabilities = Capabilities(setOf(Capability.Polls))
    private val unsupported = Outcome.Failure(SessionError.Unsupported(capability = null))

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
    fun `every timeline function is unsupported`() =
        runTest {
            val timelines = session.timelines
            assertEquals(unsupported, timelines.timeline(TimelineKind.Home, Cursor("max_id=1")))
            assertEquals(unsupported, timelines.thread("1"))
        }

    @Test
    fun `every profile function is unsupported`() =
        runTest {
            val profiles = session.profiles
            assertEquals(unsupported, profiles.profile("1"))
            assertEquals(unsupported, profiles.posts("1", null))
            assertEquals(unsupported, profiles.relationship("1"))
            assertEquals(unsupported, profiles.setFollowing("1", follow = true))
        }

    @Test
    fun `notifications and search are unsupported`() =
        runTest {
            assertEquals(unsupported, session.notifications.notifications(null))
            assertEquals(unsupported, session.search.search("cats"))
        }

    @Test
    fun `every publishing function is unsupported`() =
        runTest {
            val publishing = session.publishing
            assertEquals(unsupported, publishing.publish(PostDraft(text = "hi", visibility = Visibility.Public)))
            assertEquals(unsupported, publishing.delete("1"))
            val media =
                MediaUpload(fileName = "a.png", mimeType = "image/png", description = "a cat", bytes = byteArrayOf(1))
            assertEquals(unsupported, publishing.upload(media))
            assertEquals(unsupported, publishing.vote("1", listOf(0)))
        }

    @Test
    fun `every interaction function is unsupported`() =
        runTest {
            val interactions = session.interactions
            assertEquals(unsupported, interactions.setFavourite("1", favourite = true))
            assertEquals(unsupported, interactions.setBoost("1", boost = true))
            assertEquals(unsupported, interactions.setBookmark("1", bookmark = true))
            assertEquals(unsupported, interactions.setReaction("1", "🔥", react = true))
        }

    @Test
    fun `every direct message function is unsupported`() =
        runTest {
            val messages = session.directMessages
            assertEquals(unsupported, messages.conversations(null))
            assertEquals(unsupported, messages.chats(null))
            assertEquals(unsupported, messages.chatMessages("1", null))
            assertEquals(unsupported, messages.sendChatMessage("1", "hi"))
            assertEquals(unsupported, messages.openChat("1"))
        }

    @Test
    fun `push and settings functions are unsupported and the stream is empty`() =
        runTest {
            assertEquals(unsupported, session.push.subscribe(PushSubscription("https://push.test", "key", "auth")))
            assertEquals(unsupported, session.push.unsubscribe())
            assertEquals(unsupported, session.settingsStore.read("wired"))
            assertEquals(unsupported, session.settingsStore.write("wired", "{}"))
            assertTrue(
                session.streaming
                    .events()
                    .toList()
                    .isEmpty(),
            )
        }
}
