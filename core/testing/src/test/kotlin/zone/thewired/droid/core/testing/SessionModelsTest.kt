package zone.thewired.droid.core.testing

import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.model.ConversationSummary
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.PollDraft
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.time.Instant

class SessionModelsTest {
    private val author = SampleData.author()
    private val post = SampleData.post()

    @Test
    fun `session errors carry their details`() {
        assertEquals("offline", SessionError.Network("offline").detail)
        assertEquals(Capability.Polls, SessionError.Unsupported(Capability.Polls).capability)
        val server = SessionError.Server(status = 500, message = "boom")
        assertEquals(500, server.status)
        assertEquals("boom", server.message)
        assertEquals(30L, SessionError.RateLimited(retryAfterSeconds = 30L).retryAfterSeconds)
        assertEquals(SessionError.Unauthorized, SessionError.Unauthorized)
        assertEquals(SessionError.NotFound, SessionError.NotFound)
    }

    @Test
    fun `timeline kinds are told apart`() {
        val kinds =
            setOf(
                TimelineKind.Home,
                TimelineKind.Local,
                TimelineKind.Federated,
                TimelineKind.Bookmarks,
                TimelineKind.Hashtag("cats"),
            )

        assertEquals(5, kinds.size)
        assertEquals("cats", TimelineKind.Hashtag("cats").name)
    }

    @Test
    fun `thread, search and poll drafts hold what they were given`() {
        val thread = PostThread(ancestors = emptyList(), focus = post, descendants = listOf(post))
        val results = SearchResults(accounts = listOf(author), posts = listOf(post), hashtags = listOf("cats"))
        val poll = PollDraft(options = listOf("a", "b"), expiresInSeconds = 60, isMultipleChoice = true)

        assertEquals(post, thread.focus)
        assertEquals(listOf(post), thread.descendants)
        assertEquals(listOf("cats"), results.hashtags)
        assertEquals(listOf(author), results.accounts)
        assertEquals(listOf(post), results.posts)
        assertEquals(60, poll.expiresInSeconds)
        assertEquals(true, poll.isMultipleChoice)
        assertEquals(listOf("a", "b"), poll.options)
    }

    @Test
    fun `stream events hold their payloads`() {
        val notification =
            Notification(
                id = "n1",
                type = NotificationType.Mention,
                createdAt = Instant.fromEpochSeconds(0),
                account = author,
                post = post,
                reaction = null,
            )
        val conversation =
            ConversationSummary(id = "c1", participants = listOf(author), lastPost = post, isUnread = true)
        val chat =
            Chat(
                id = "ch1",
                participant = author,
                lastMessage = null,
                unreadCount = 0,
                updatedAt = Instant.fromEpochSeconds(0),
            )

        assertEquals(TimelineKind.Home, StreamEvent.NewPost(TimelineKind.Home, post).timeline)
        assertEquals(post, StreamEvent.NewPost(TimelineKind.Home, post).post)
        assertEquals("7", StreamEvent.PostDeleted("7").postId)
        assertEquals(notification, StreamEvent.NewNotification(notification).notification)
        assertEquals(conversation, StreamEvent.ConversationUpdated(conversation).conversation)
        assertEquals(chat, StreamEvent.ChatUpdated(chat).chat)
    }

    @Test
    fun `media uploads compare their bytes by content`() {
        val upload = upload()

        assertEquals(upload, upload())
        assertEquals(upload.hashCode(), upload().hashCode())
        assertNotEquals(upload, upload(bytes = byteArrayOf(3)))
        assertNotEquals(upload, upload(fileName = "b.png"))
        assertNotEquals(upload, upload(mimeType = "image/gif"))
        assertNotEquals(upload, upload(description = "other"))
        assertNotEquals<Any>(upload, "a.png")
        assertEquals("MediaUpload(fileName=a.png, mimeType=image/png, bytes=2)", upload.toString())
    }

    @Test
    fun `media uploads know whether they are empty`() {
        assertEquals(false, upload().isEmpty())
        assertEquals(true, upload(bytes = byteArrayOf()).isEmpty())
    }

    private fun upload(
        fileName: String = "a.png",
        mimeType: String = "image/png",
        description: String = "alt",
        bytes: ByteArray = byteArrayOf(1, 2),
    ): MediaUpload = MediaUpload(fileName = fileName, mimeType = mimeType, description = description, bytes = bytes)
}
