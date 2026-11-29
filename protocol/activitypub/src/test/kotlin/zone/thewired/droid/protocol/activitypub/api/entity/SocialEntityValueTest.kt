package zone.thewired.droid.protocol.activitypub.api.entity

import kotlin.test.Test

class SocialEntityValueTest {
    private val ada = AccountEntity(id = "1", username = "ada", acct = "ada")
    private val status = StatusEntity(id = "10", createdAt = "2026-11-20T09:15:30.000Z", account = ada)
    private val statuses = listOf(status)

    @Test
    fun `context has value semantics`() {
        val full = ContextEntity(ancestors = statuses, descendants = statuses)
        assertValueSemantics(
            full = full,
            minimal = ContextEntity(),
            variants = listOf(ContextEntity(descendants = statuses), ContextEntity(ancestors = statuses)),
        )
    }

    @Test
    fun `conversation has value semantics`() {
        val full = ConversationEntity(id = "c", accounts = listOf(ada), lastStatus = status, isUnread = true)
        assertValueSemantics(
            full = full,
            minimal = ConversationEntity(id = "c"),
            variants =
                listOf(
                    full.copy(id = "d"),
                    ConversationEntity(id = "c", lastStatus = status, isUnread = true),
                    ConversationEntity(id = "c", accounts = listOf(ada), isUnread = true),
                    ConversationEntity(id = "c", accounts = listOf(ada), lastStatus = status),
                ),
        )
    }

    @Test
    fun `notification has value semantics`() {
        val at = "2026-11-20T09:15:30.000Z"
        val type = "pleroma:emoji_reaction"
        val full =
            NotificationEntity(
                id = "n",
                type = type,
                createdAt = at,
                account = ada,
                status = status,
                emoji = ":blob:",
                emojiUrl = "u",
            )
        assertValueSemantics(
            full = full,
            minimal = NotificationEntity(id = "n", type = type, createdAt = at, account = ada),
            variants =
                listOf(
                    full.copy(id = "m"),
                    full.copy(type = "mention"),
                    full.copy(createdAt = "2026-11-21T00:00:00.000Z"),
                    full.copy(account = ada.copy(id = "2")),
                    NotificationEntity(id = "n", type = type, createdAt = at, account = ada, emoji = ":blob:"),
                    NotificationEntity(id = "n", type = type, createdAt = at, account = ada, emojiUrl = "u"),
                    NotificationEntity(id = "n", type = type, createdAt = at, account = ada, status = status),
                ),
        )
    }

    @Test
    fun `relationship has value semantics`() {
        val full = relationship()
        assertValueSemantics(
            full = full,
            minimal = RelationshipEntity(id = "7"),
            variants =
                listOf(
                    full.copy(id = "8"),
                    RelationshipEntity(id = "7", isFollowedBy = true, isRequested = true, isBlocking = true),
                    RelationshipEntity(id = "7", isFollowing = true, isRequested = true, isMuting = true),
                    RelationshipEntity(id = "7", isFollowing = true, isFollowedBy = true, isBlocking = true),
                    RelationshipEntity(id = "7", isFollowedBy = true, isRequested = true, isMuting = true),
                    RelationshipEntity(id = "7", isFollowing = true, isBlocking = true, isMuting = true),
                ),
        )
    }

    @Test
    fun `search results have value semantics`() {
        val tags = listOf(TagEntity(name = "kotlin"))
        val full = SearchResultsEntity(accounts = listOf(ada), statuses = statuses, hashtags = tags)
        assertValueSemantics(
            full = full,
            minimal = SearchResultsEntity(),
            variants =
                listOf(
                    SearchResultsEntity(statuses = statuses, hashtags = tags),
                    SearchResultsEntity(accounts = listOf(ada), hashtags = tags),
                    SearchResultsEntity(accounts = listOf(ada), statuses = statuses),
                ),
        )
    }

    /** A relationship with every flag set. */
    private fun relationship(): RelationshipEntity =
        RelationshipEntity(
            id = "7",
            isFollowing = true,
            isFollowedBy = true,
            isRequested = true,
            isBlocking = true,
            isMuting = true,
        )
}
