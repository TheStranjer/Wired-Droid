package zone.thewired.droid.protocol.activitypub.api.entity

import kotlin.test.Test

class ChatValueTest {
    private val account = AccountEntity(id = "1", username = "ada", acct = "ada")
    private val message = ChatMessageEntity(id = "m", chatId = "c", accountId = "1", createdAt = "t")

    @Test
    fun `emoji reaction has value semantics`() {
        val full = EmojiReactionEntity(name = "a", count = 2, isMine = true, url = "https://x.test/a.png")
        assertValueSemantics(
            full = full,
            minimal = EmojiReactionEntity(name = "a"),
            variants =
                listOf(
                    full.copy(name = "b"),
                    full.copy(count = 0),
                    full.copy(isMine = false),
                    full.copy(url = null),
                ),
        )
    }

    @Test
    fun `pleroma status block has value semantics`() {
        val full = PleromaStatusEntity(emojiReactions = listOf(EmojiReactionEntity(name = "a")), isLocal = true)
        assertValueSemantics(
            full = full,
            minimal = PleromaStatusEntity(),
            variants = listOf(full.copy(emojiReactions = emptyList()), full.copy(isLocal = false)),
        )
    }

    @Test
    fun `chat message has value semantics`() {
        val full =
            message.copy(
                content = "hi",
                attachment = MediaEntity(id = "a", type = "image"),
                emojis = listOf(EmojiEntity(shortcode = "a", url = "u")),
                isUnread = true,
            )
        assertValueSemantics(
            full = full,
            minimal = message,
            variants =
                listOf(
                    full.copy(id = "n"),
                    full.copy(chatId = "d"),
                    full.copy(accountId = "2"),
                    full.copy(content = null),
                    full.copy(createdAt = "u"),
                    full.copy(attachment = null),
                    full.copy(emojis = emptyList()),
                    full.copy(isUnread = false),
                ),
        )
    }

    @Test
    fun `chat has value semantics`() {
        val full = ChatEntity(id = "c", account = account, unread = 2, updatedAt = "t", lastMessage = message)
        assertValueSemantics(
            full = full,
            minimal = ChatEntity(id = "c", account = account, updatedAt = "t"),
            variants =
                listOf(
                    full.copy(id = "d"),
                    full.copy(account = account.copy(id = "2")),
                    full.copy(unread = 0),
                    full.copy(updatedAt = "u"),
                    full.copy(lastMessage = null),
                ),
        )
    }
}
