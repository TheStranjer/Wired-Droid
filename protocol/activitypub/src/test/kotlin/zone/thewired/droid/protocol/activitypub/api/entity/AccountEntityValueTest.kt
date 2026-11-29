package zone.thewired.droid.protocol.activitypub.api.entity

import kotlin.test.Test

class AccountEntityValueTest {
    @Test
    fun `account has value semantics`() {
        val full =
            AccountEntity(
                id = "1",
                username = "ada",
                acct = "ada@x.test",
                displayName = "Ada",
                isLocked = true,
                isBot = true,
                avatar = "a",
                avatarStatic = "as",
                header = "h",
                note = "<p>n</p>",
                url = "https://x.test/@ada",
                createdAt = "2022-11-03T00:00:00.000Z",
                followersCount = 1,
                followingCount = 2,
                statusesCount = 3,
                emojis = listOf(EmojiEntity(shortcode = "a", url = "u")),
                fields = listOf(FieldEntity(name = "n", value = "v")),
            )
        assertValueSemantics(
            full = full,
            minimal = AccountEntity(id = "1", username = "ada", acct = "ada@x.test"),
            variants =
                listOf(
                    full.copy(id = "2"),
                    full.copy(username = "bob"),
                    full.copy(acct = "bob@x.test"),
                    full.copy(displayName = ""),
                    full.copy(isLocked = false),
                    full.copy(isBot = false),
                    full.copy(avatar = ""),
                    full.copy(avatarStatic = ""),
                    full.copy(header = ""),
                    full.copy(note = ""),
                    full.copy(url = ""),
                    full.copy(createdAt = ""),
                    full.copy(followersCount = 0),
                    full.copy(followingCount = 0),
                    full.copy(statusesCount = 0),
                    full.copy(emojis = emptyList()),
                    full.copy(fields = emptyList()),
                ),
        )
    }
}
