package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.api.entity.NotificationEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class NotificationMappingTest {
    private fun entity(
        type: String,
        emoji: String? = null,
        emojiUrl: String? = null,
        createdAt: String = "2026-11-25T10:00:00.000Z",
    ): NotificationEntity =
        NotificationEntity(
            id = "n1",
            type = type,
            createdAt = createdAt,
            account = AccountEntity(id = "2", username = "u", acct = "u"),
            emoji = emoji,
            emojiUrl = emojiUrl,
        )

    @Test
    fun `maps the notifications fixture`() {
        val entities = ApiJson.decodeFromString<List<NotificationEntity>>(Fixtures.read("api/notifications.json"))
        val mention =
            samplePost(
                id = "111000000000000001",
                url = "https://social.example/@bob/111000000000000001",
                author = sampleBob,
                createdAt = "2026-11-25T10:00:00Z",
                content = "<p>@ada the build is green again</p>",
            ).copy(
                mentions = listOf(Handle("ada", SAMPLE_HOST)),
                replyToId = "111222333444555666",
                replyTo = Handle("ada", SAMPLE_HOST),
            )
        val compilers = sampleCompilersPost()
        val expected =
            listOf(
                Notification(
                    id = "9001",
                    type = NotificationType.Mention,
                    createdAt = Instant.parse("2026-11-25T10:00:00Z"),
                    account = sampleBob,
                    post = mention,
                    reaction = null,
                ),
                Notification(
                    id = "9002",
                    type = NotificationType.Boost,
                    createdAt = Instant.parse("2026-11-25T10:05:00Z"),
                    account = sampleGrace,
                    post = compilers.copy(boostsCount = 1),
                    reaction = null,
                ),
                Notification(
                    id = "9003",
                    type = NotificationType.Favourite,
                    createdAt = Instant.parse("2026-11-25T10:10:00Z"),
                    account = sampleBob,
                    post = compilers.copy(favouritesCount = 1),
                    reaction = null,
                ),
                Notification(
                    id = "9004",
                    type = NotificationType.Follow,
                    createdAt = Instant.parse("2026-11-25T10:15:00Z"),
                    account = sampleGrace,
                    post = null,
                    reaction = null,
                ),
                Notification(
                    id = "9005",
                    type = NotificationType.Reaction,
                    createdAt = Instant.parse("2026-11-25T10:20:00Z"),
                    account = sampleBob,
                    post = compilers,
                    reaction = Reaction(emoji = "🔥", url = null, count = 1, isMine = false),
                ),
            )
        assertEquals(expected, entities.map { it.toNotification(SAMPLE_HOST) })
    }

    @Test
    fun `reads whether a notification was seen`() {
        val seen = ApiJson.decodeFromString<List<NotificationEntity>>(Fixtures.read("api/notifications-seen.json"))
        val unsaid = ApiJson.decodeFromString<List<NotificationEntity>>(Fixtures.read("api/notifications.json"))

        assertEquals(listOf(true, false), seen.map { it.toNotification(SAMPLE_HOST).isSeen })
        unsaid.forEach { assertNull(it.toNotification(SAMPLE_HOST).isSeen) }
    }

    @Test
    fun `maps every notification type string`() {
        val expected =
            mapOf(
                "mention" to NotificationType.Mention,
                "reblog" to NotificationType.Boost,
                "favourite" to NotificationType.Favourite,
                "follow" to NotificationType.Follow,
                "follow_request" to NotificationType.FollowRequest,
                "poll" to NotificationType.PollEnded,
                "update" to NotificationType.PostEdited,
                "status" to NotificationType.NewPost,
                "pleroma:emoji_reaction" to NotificationType.Reaction,
                "emoji_reaction" to NotificationType.Reaction,
                "quote" to NotificationType.Quote,
                "pleroma:chat_mention" to NotificationType.ChatMention,
                "admin.sign_up" to NotificationType.Other,
            )
        val actual = expected.keys.associateWith { entity(it).toNotification(SAMPLE_HOST).type }
        assertEquals(expected, actual)
    }

    @Test
    fun `every known kind has a wire name, reactions by their dialect name`() {
        assertEquals("mention", NotificationType.Mention.wireName())
        assertEquals("reblog", NotificationType.Boost.wireName())
        assertEquals("pleroma:emoji_reaction", NotificationType.Reaction.wireName())
        assertNull(NotificationType.Other.wireName())
        NotificationType.entries
            .filter { it != NotificationType.Other }
            .forEach { assertEquals(it, it.wireName()?.toNotificationType()) }
    }

    @Test
    fun `maps a quote with the quoting post`() {
        val entity = ApiJson.decodeFromString<NotificationEntity>(Fixtures.read("api/notification-quote.json"))
        val expected =
            Notification(
                id = "9101",
                type = NotificationType.Quote,
                createdAt = Instant.parse("2026-11-25T11:00:00Z"),
                account = sampleBob,
                post =
                    samplePost(
                        id = "111000000000000002",
                        url = "https://social.example/@bob/111000000000000002",
                        author = sampleBob,
                        createdAt = "2026-11-25T11:00:00Z",
                        content = "<p>Strict poets, indeed.</p>",
                    ),
                reaction = null,
            )
        assertEquals(expected, entity.toNotification(SAMPLE_HOST))
    }

    @Test
    fun `maps a chat mention without a post`() {
        val entity = ApiJson.decodeFromString<NotificationEntity>(Fixtures.read("api/notification-chat-mention.json"))
        val expected =
            Notification(
                id = "9102",
                type = NotificationType.ChatMention,
                createdAt = Instant.parse("2026-11-25T11:05:00Z"),
                account = sampleGrace,
                post = null,
                reaction = null,
            )
        assertEquals(expected, entity.toNotification(SAMPLE_HOST))
    }

    @Test
    fun `keeps the custom emoji url of a reaction`() {
        val notification =
            entity("pleroma:emoji_reaction", emoji = "blobcat", emojiUrl = "https://wired.example/emoji/blobcat.png")
                .toNotification(SAMPLE_HOST)
        assertEquals(
            Reaction(emoji = "blobcat", url = "https://wired.example/emoji/blobcat.png", count = 1, isMine = false),
            notification.reaction,
        )
    }

    @Test
    fun `strips the colons around a custom reaction's shortcode`() {
        val url = "https://poster.place/client/emoji/anime/jahy_smug.gif"
        assertEquals(
            Reaction(emoji = "jahy_smug", url = url, count = 1, isMine = false),
            entity("pleroma:emoji_reaction", emoji = ":jahy_smug:", emojiUrl = url)
                .toNotification(SAMPLE_HOST)
                .reaction,
        )
    }

    @Test
    fun `keeps a unicode reaction as sent`() {
        assertEquals(
            Reaction(emoji = "❤️", url = null, count = 1, isMine = false),
            entity("pleroma:emoji_reaction", emoji = "❤️").toNotification(SAMPLE_HOST).reaction,
        )
    }

    @Test
    fun `keeps the colons of a shortcode that has no image`() {
        assertEquals(
            Reaction(emoji = ":blobcat:", url = null, count = 1, isMine = false),
            entity("pleroma:emoji_reaction", emoji = ":blobcat:").toNotification(SAMPLE_HOST).reaction,
        )
    }

    @Test
    fun `leaves the reaction unset without an emoji`() {
        assertNull(entity("emoji_reaction").toNotification(SAMPLE_HOST).reaction)
    }

    @Test
    fun `maps an unparseable time to the epoch`() {
        assertEquals(
            Instant.fromEpochSeconds(0),
            entity("follow", createdAt = "later").toNotification(SAMPLE_HOST).createdAt,
        )
    }
}
