package zone.thewired.droid.protocol.activitypub.api.entity

import kotlin.test.Test

class StatusEntityValueTest {
    private val author = AccountEntity(id = "1", username = "ada", acct = "ada")

    @Test
    fun `status has value semantics`() {
        val full =
            StatusEntity(
                id = "1",
                uri = "https://x.test/statuses/1",
                url = "https://x.test/@ada/1",
                createdAt = "2026-11-20T09:15:30.000Z",
                editedAt = "2026-11-20T09:20:00.000Z",
                account = author,
                content = "<p>hi</p>",
                spoilerText = "cw",
                isSensitive = true,
                visibility = "private",
                mediaAttachments = listOf(MediaEntity(id = "m", type = "image")),
                poll = PollEntity(id = "p"),
                mentions = listOf(MentionEntity(id = "2", username = "bob", acct = "bob")),
                tags = listOf(TagEntity(name = "kotlin")),
                emojis = listOf(EmojiEntity(shortcode = "a", url = "u")),
                inReplyToId = "0",
                inReplyToAccountId = "3",
                repliesCount = 1,
                reblogsCount = 2,
                favouritesCount = 3,
                isFavourited = true,
                isReblogged = true,
                isBookmarked = true,
                isPinned = true,
                reblog = StatusEntity(id = "9", createdAt = "2026-11-19T00:00:00.000Z", account = author),
                pleroma = PleromaStatusEntity(isLocal = true),
            )
        assertValueSemantics(
            full = full,
            minimal = StatusEntity(id = "1", createdAt = "2026-11-20T09:15:30.000Z", account = author),
            variants = full.variants(),
        )
    }

    private fun StatusEntity.variants(): List<StatusEntity> =
        listOf(
            copy(id = "2"),
            copy(uri = ""),
            copy(url = null),
            copy(createdAt = "2026-01-01T00:00:00.000Z"),
            copy(editedAt = null),
            copy(account = author.copy(id = "5")),
            copy(content = ""),
            copy(spoilerText = ""),
            copy(isSensitive = false),
            copy(visibility = "public"),
            copy(mediaAttachments = emptyList()),
            copy(poll = null),
            copy(mentions = emptyList()),
            copy(tags = emptyList()),
            copy(emojis = emptyList()),
            copy(inReplyToId = null),
            copy(inReplyToAccountId = null),
            copy(repliesCount = 0),
            copy(reblogsCount = 0),
            copy(favouritesCount = 0),
            copy(isFavourited = false),
            copy(isReblogged = false),
            copy(isBookmarked = false),
            copy(isPinned = false),
            copy(reblog = null),
            copy(pleroma = null),
        )
}
