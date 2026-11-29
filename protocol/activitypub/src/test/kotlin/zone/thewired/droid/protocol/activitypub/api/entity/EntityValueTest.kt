package zone.thewired.droid.protocol.activitypub.api.entity

import kotlin.test.Test

class EntityValueTest {
    @Test
    fun `emoji has value semantics`() {
        val full = EmojiEntity(shortcode = "a", url = "https://x.test/a.png", staticUrl = "https://x.test/s.png")
        assertValueSemantics(
            full = full,
            minimal = EmojiEntity(shortcode = "a", url = "https://x.test/a.png"),
            variants = listOf(full.copy(shortcode = "b"), full.copy(url = "u"), full.copy(staticUrl = "t")),
        )
    }

    @Test
    fun `field has value semantics`() {
        val full = FieldEntity(name = "n", value = "v", verifiedAt = "2024-03-01T12:30:00.000+00:00")
        assertValueSemantics(
            full = full,
            minimal = FieldEntity(name = "n", value = "v"),
            variants = listOf(full.copy(name = "m"), full.copy(value = "w"), full.copy(verifiedAt = null)),
        )
    }

    @Test
    fun `media size has value semantics`() {
        val full = MediaSizeEntity(width = 1, height = 2)
        assertValueSemantics(
            full = full,
            minimal = MediaSizeEntity(),
            variants = listOf(full.copy(width = 3), full.copy(height = 4)),
        )
    }

    @Test
    fun `media meta has value semantics`() {
        val full = MediaMetaEntity(original = MediaSizeEntity(width = 1, height = 2))
        assertValueSemantics(
            full = full,
            minimal = MediaMetaEntity(),
            variants = listOf(full.copy(original = MediaSizeEntity(width = 5, height = 6))),
        )
    }

    @Test
    fun `media has value semantics`() {
        val full =
            MediaEntity(
                id = "1",
                type = "image",
                url = "https://x.test/o.jpg",
                previewUrl = "https://x.test/p.jpg",
                remoteUrl = "https://y.test/o.jpg",
                description = "alt",
                blurhash = "LEHV6n",
                meta = MediaMetaEntity(original = MediaSizeEntity(width = 1, height = 2)),
            )
        assertValueSemantics(
            full = full,
            minimal = MediaEntity(id = "1", type = "image"),
            variants =
                listOf(
                    full.copy(id = "2"),
                    full.copy(type = "video"),
                    full.copy(url = "u"),
                    full.copy(previewUrl = null),
                    full.copy(remoteUrl = null),
                    full.copy(description = null),
                    full.copy(blurhash = null),
                    full.copy(meta = null),
                ),
        )
    }

    @Test
    fun `poll option has value semantics`() {
        val full = PollOptionEntity(title = "t", votesCount = 1)
        assertValueSemantics(
            full = full,
            minimal = PollOptionEntity(title = "t"),
            variants = listOf(full.copy(title = "u"), full.copy(votesCount = null)),
        )
    }

    @Test
    fun `poll has value semantics`() {
        val full =
            PollEntity(
                id = "p",
                expiresAt = "2026-11-28T18:00:00.000Z",
                isExpired = true,
                isMultiple = true,
                votesCount = 3,
                votersCount = 2,
                options = listOf(PollOptionEntity(title = "a", votesCount = 1)),
                hasVoted = true,
                ownVotes = listOf(0),
                emojis = listOf(EmojiEntity(shortcode = "a", url = "u")),
            )
        assertValueSemantics(
            full = full,
            minimal = PollEntity(id = "p"),
            variants =
                listOf(
                    full.copy(id = "q"),
                    full.copy(expiresAt = null),
                    full.copy(isExpired = false),
                    full.copy(isMultiple = false),
                    full.copy(votesCount = 4),
                    full.copy(votersCount = null),
                    full.copy(options = emptyList()),
                    full.copy(hasVoted = false),
                    full.copy(ownVotes = emptyList()),
                    full.copy(emojis = emptyList()),
                ),
        )
    }

    @Test
    fun `mention has value semantics`() {
        val full = MentionEntity(id = "1", username = "bob", acct = "bob@x.test", url = "https://x.test/@bob")
        assertValueSemantics(
            full = full,
            minimal = MentionEntity(id = "1", username = "bob", acct = "bob@x.test"),
            variants =
                listOf(
                    full.copy(id = "2"),
                    full.copy(username = "eve"),
                    full.copy(acct = "eve@x.test"),
                    full.copy(url = ""),
                ),
        )
    }

    @Test
    fun `tag has value semantics`() {
        val full = TagEntity(name = "kotlin", url = "https://x.test/tags/kotlin")
        assertValueSemantics(
            full = full,
            minimal = TagEntity(name = "kotlin"),
            variants = listOf(full.copy(name = "java"), full.copy(url = "")),
        )
    }
}
