package zone.thewired.droid.feature.dms

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.model.ChatMessage
import zone.thewired.droid.core.model.ConversationSummary
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.testing.SampleData
import kotlin.time.Instant

/** Conversations, chats and messages for the direct-message tests. */
internal object DmsFixtures {
    /** The moment the screens are drawn at, a day after the sample posts were written. */
    val now: Instant = Instant.fromEpochSeconds(1_700_086_400L)

    /** An hour before [now]. */
    val anHourAgo: Instant = Instant.fromEpochSeconds(1_700_082_800L)

    /** The id of the signed-in account in [SampleData.accountKey]. */
    const val OWN_ID: String = "1"

    /** The emoji `:blob-cat:`, which names in the tests use. */
    val blobCat: CustomEmoji = CustomEmoji(shortcode = "blob-cat", url = "https://wired.test/blob-cat.png")

    /** The account with the server id [id], named [name], without an avatar. */
    fun author(
        id: String = "2",
        name: String = "Lain",
        emojis: List<CustomEmoji> = emptyList(),
    ): Author = SampleData.author(id).copy(displayName = name, avatarUrl = null, emojis = emojis)

    /** A plain post with the server id [id] and [content], without media or poll. */
    fun post(
        id: String = "p1",
        content: String = "<p>Hello direct</p>",
    ): Post {
        val sample = SampleData.post(id)
        return sample.copy(
            author = author(),
            content = content,
            emojis = emptyList(),
            spoilerText = "",
            isSensitive = false,
            media = emptyList(),
            poll = null,
            reactions = emptyList(),
        )
    }

    /** A conversation with [participants], whose newest post is [lastPost]. */
    fun conversation(
        id: String = "d1",
        participants: List<Author> = listOf(author()),
        lastPost: Post? = post(),
        isUnread: Boolean = false,
    ): ConversationSummary =
        ConversationSummary(id = id, participants = participants, lastPost = lastPost, isUnread = isUnread)

    /** A picture attached to a message. */
    fun attachment(): MediaAttachment =
        SampleData
            .post("1")
            .media
            .first()
            .copy(description = "A chat picture")

    /** A message with the server id [id] in the chat `c1`, written by the account [authorId]. */
    fun message(
        id: String = "m1",
        authorId: String = "2",
        content: String = "<p>Hello chat</p>",
        attachment: MediaAttachment? = null,
    ): ChatMessage =
        ChatMessage(
            id = id,
            chatId = "c1",
            authorId = authorId,
            content = content,
            createdAt = anHourAgo,
            attachment = attachment,
            emojis = emptyList(),
            isUnread = false,
        )

    /** A chat with the server id [id] with [participant], whose newest message is [lastMessage]. */
    fun chat(
        id: String = "c1",
        participant: Author = author(),
        lastMessage: ChatMessage? = message(),
        unreadCount: Int = 0,
    ): Chat =
        Chat(
            id = id,
            participant = participant,
            lastMessage = lastMessage,
            unreadCount = unreadCount,
            updatedAt = anHourAgo,
        )
}
