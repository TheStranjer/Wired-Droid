package zone.thewired.droid.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class SocialModelsTest {
    private val time = Instant.fromEpochSeconds(1_700_000_000)

    private val author =
        Author(
            id = "1",
            handle = Handle("alice", "example.social"),
            displayName = "Alice",
            avatarUrl = null,
            emojis = emptyList(),
            isBot = false,
            isLocked = false,
        )

    private val attachment =
        MediaAttachment(
            id = "m1",
            type = MediaType.Image,
            url = "https://example.social/m1.png",
            previewUrl = null,
            description = null,
            blurhash = null,
            width = null,
            height = null,
        )

    private val post =
        Post(
            id = "100",
            url = null,
            author = author,
            createdAt = time,
            editedAt = null,
            content = "<p>hi</p>",
            spoilerText = "",
            isSensitive = false,
            visibility = Visibility.Direct,
            media = emptyList(),
            poll = null,
            mentions = emptyList(),
            tags = emptyList(),
            emojis = emptyList(),
            replyToId = null,
            repliesCount = 0,
            boostsCount = 0,
            favouritesCount = 0,
            isFavourited = false,
            isBoosted = false,
            isBookmarked = false,
            reactions = emptyList(),
            boost = null,
        )

    private val reaction = Reaction(emoji = "👍", url = null, count = 1, isMine = false)

    @Test
    fun `notification holds a post without a reaction`() {
        val notification =
            Notification(
                id = "n1",
                type = NotificationType.Mention,
                createdAt = time,
                account = author,
                post = post,
                reaction = null,
            )
        assertEquals(post, notification.post)
        assertNull(notification.reaction)
    }

    @Test
    fun `notification holds a reaction and copies`() {
        val notification =
            Notification(
                id = "n2",
                type = NotificationType.Reaction,
                createdAt = time,
                account = author,
                post = post,
                reaction = reaction,
            )
        assertEquals(reaction, notification.reaction)
        val follow = notification.copy(type = NotificationType.Follow, post = null, reaction = null)
        assertNull(follow.post)
        assertNotEquals(notification, follow)
        assertEquals(notification, follow.copy(type = NotificationType.Reaction, post = post, reaction = reaction))
    }

    @Test
    fun `notification types cover the known kinds and an unknown one`() {
        assertEquals(10, NotificationType.entries.size)
        assertTrue(NotificationType.Other in NotificationType.entries)
        assertEquals(NotificationType.FollowRequest, NotificationType.valueOf("FollowRequest"))
    }

    @Test
    fun `profile keeps a verified field`() {
        val field = ProfileField(name = "web", value = """<a href="https://a.example">a</a>""", verifiedAt = time)
        val profile =
            Profile(
                author = author,
                note = "<p>bio</p>",
                headerUrl = null,
                url = "https://example.social/@alice",
                fields = listOf(field),
                followersCount = 3,
                followingCount = 4,
                postsCount = 5,
                createdAt = null,
            )
        assertEquals(time, profile.fields.single().verifiedAt)
        assertEquals(3, profile.followersCount)
        assertNull(profile.createdAt)
        assertEquals(time, profile.copy(createdAt = time).createdAt)
        assertNull(field.copy(verifiedAt = null).verifiedAt)
    }

    @Test
    fun `relationship compares by value`() {
        val relationship =
            Relationship(
                accountId = "2",
                isFollowing = true,
                isFollowedBy = false,
                isRequested = false,
                isBlocking = false,
                isMuting = true,
            )
        assertTrue(relationship.isFollowing)
        assertFalse(relationship.isFollowedBy)
        assertFalse(relationship.isRequested)
        assertFalse(relationship.isBlocking)
        assertTrue(relationship.isMuting)
        assertNotEquals(relationship, relationship.copy(isMuting = false))
        assertEquals(relationship, relationship.copy())
    }

    @Test
    fun `conversation summary holds participants and a last post`() {
        val summary =
            ConversationSummary(id = "c1", participants = listOf(author), lastPost = post, isUnread = true)
        assertEquals(listOf(author), summary.participants)
        assertEquals(post, summary.lastPost)
        assertTrue(summary.isUnread)
        assertNull(summary.copy(lastPost = null).lastPost)
    }

    @Test
    fun `chat holds a last message with an attachment`() {
        val message =
            ChatMessage(
                id = "msg1",
                chatId = "chat1",
                authorId = "1",
                content = "<p>hello</p>",
                createdAt = time,
                attachment = attachment,
                emojis = listOf(CustomEmoji(shortcode = "blob", url = "https://example.social/blob.png")),
                isUnread = true,
            )
        val chat = Chat(id = "chat1", participant = author, lastMessage = message, unreadCount = 2, updatedAt = time)
        assertEquals(attachment, chat.lastMessage?.attachment)
        assertEquals("chat1", chat.lastMessage?.chatId)
        assertEquals(2, chat.unreadCount)
        assertNull(chat.copy(lastMessage = null).lastMessage)
        assertEquals(chat, chat.copy())
        assertFalse(message.copy(isUnread = false).isUnread)
    }
}
