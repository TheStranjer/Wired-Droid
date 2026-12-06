package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.ProfileField
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.api.entity.FieldEntity
import zone.thewired.droid.protocol.activitypub.api.entity.MentionEntity
import zone.thewired.droid.protocol.activitypub.api.entity.PleromaAccountEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class AccountMappingTest {
    private val host = "example.social"

    private fun account(
        acct: String = "ada",
        username: String = "ada",
    ): AccountEntity = AccountEntity(id = "1", username = username, acct = acct)

    @Test
    fun `maps the account fixture to a profile`() {
        val entity = ApiJson.decodeFromString<AccountEntity>(Fixtures.read("api/account.json"))
        val author =
            Author(
                id = "109301234567890123",
                handle = Handle("ada", host),
                displayName = "Ada :wave:",
                avatarUrl = "https://wired.example/system/accounts/avatars/109/301/ada_static.png",
                emojis = listOf(CustomEmoji("wave", "https://wired.example/system/emojis/wave.png")),
                isBot = false,
                isLocked = true,
            )
        val expected =
            Profile(
                author = author,
                note = "<p>Writes compilers and bad puns.</p>",
                headerUrl = "https://wired.example/system/accounts/headers/109/301/ada.png",
                url = "https://wired.example/@ada",
                fields =
                    listOf(
                        ProfileField(
                            name = "Website",
                            value = """<a href="https://ada.example" rel="me">ada.example</a>""",
                            verifiedAt = Instant.parse("2024-03-01T12:30:00Z"),
                        ),
                        ProfileField(name = "Pronouns", value = "she/her", verifiedAt = null),
                    ),
                followersCount = 1204,
                followingCount = 311,
                postsCount = 5678,
                createdAt = Instant.parse("2022-11-03T00:00:00Z"),
            )
        assertEquals(expected, entity.toProfile(host))
        assertEquals(author, entity.toAuthor(host))
    }

    @Test
    fun `puts a local account on the local host`() {
        assertEquals(Handle("ada", host), account(acct = "ada").toHandle(host))
    }

    @Test
    fun `keeps the host of a remote account`() {
        assertEquals(Handle("grace", "social.example"), account(acct = "grace@social.example").toHandle(host))
    }

    @Test
    fun `lowercases the host`() {
        assertEquals(Handle("grace", "social.example"), account(acct = "grace@Social.EXAMPLE").toHandle(host))
        assertEquals(Handle("ada", host), account().toHandle("Example.Social"))
    }

    @Test
    fun `falls back to a sanitised username on an invalid user name`() {
        val entity = account(acct = "bad name!@remote.example", username = "bad name!")
        assertEquals(Handle("bad_name_", host), entity.toHandle(host))
    }

    @Test
    fun `falls back on an invalid host`() {
        assertEquals(Handle("bob", host), account(acct = "bob@not a host", username = "bob").toHandle(host))
        assertEquals(Handle("bob", host), account(acct = "bob@", username = "bob").toHandle(host))
        assertEquals(Handle("bob", host), account(acct = "a@b@c", username = "bob").toHandle(host))
    }

    @Test
    fun `uses the fqn domain for a local account on a split-domain server`() {
        val entity = account(acct = "neetzsche").copy(fqn = "neetzsche@hyperborea.news")
        assertEquals(Handle("neetzsche", "hyperborea.news"), entity.toHandle("fedi.hyperborea.news"))
    }

    @Test
    fun `uses the fqn of a remote account`() {
        val entity = account(acct = "erin@pleroma.test").copy(fqn = "erin@pleroma.test")
        assertEquals(Handle("erin", "pleroma.test"), entity.toHandle(host))
    }

    @Test
    fun `uses acct on the local host when there is no fqn`() {
        assertEquals(Handle("ada", host), account(acct = "ada").copy(fqn = "").toHandle(host))
    }

    @Test
    fun `ignores a malformed fqn`() {
        assertEquals(Handle("neetzsche", host), account(acct = "neetzsche").copy(fqn = "neetzsche").toHandle(host))
        assertEquals(Handle("bob", host), account(acct = "bob").copy(fqn = "a@b@c").toHandle(host))
    }

    @Test
    fun `falls back to unknown when nothing usable is left`() {
        assertEquals(Handle("unknown", host), account(acct = "!", username = "").toHandle(host))
    }

    @Test
    fun `maps a mention with the same host rule`() {
        val local = MentionEntity(id = "1", username = "bob", acct = "bob")
        val remote = MentionEntity(id = "2", username = "eve", acct = "eve@Far.Example")
        val odd = MentionEntity(id = "3", username = "x y", acct = "x y@far.example")
        assertEquals(Handle("bob", host), local.toHandle(host))
        assertEquals(Handle("eve", "far.example"), remote.toHandle(host))
        assertEquals(Handle("x_y", host), odd.toHandle(host))
    }

    @Test
    fun `prefers the static avatar then the animated one then null`() {
        val both = account().copy(avatar = "https://a/anim.gif", avatarStatic = "https://a/still.png")
        val animatedOnly = account().copy(avatar = "https://a/anim.gif", avatarStatic = " ")
        assertEquals("https://a/still.png", both.toAuthor(host).avatarUrl)
        assertEquals("https://a/anim.gif", animatedOnly.toAuthor(host).avatarUrl)
        assertNull(account().toAuthor(host).avatarUrl)
    }

    @Test
    fun `maps bot and locked flags and emojis onto the author`() {
        val entity = account().copy(isBot = true, isLocked = true, displayName = "Ada")
        val author = entity.toAuthor(host)
        assertEquals(true, author.isBot)
        assertEquals(true, author.isLocked)
        assertEquals("Ada", author.displayName)
        assertEquals(emptyList(), author.emojis)
    }

    @Test
    fun `maps blank profile urls and times to null`() {
        val profile = account().toProfile(host)
        assertNull(profile.headerUrl)
        assertNull(profile.url)
        assertNull(profile.createdAt)
        assertEquals(emptyList(), profile.fields)
        assertNull(account().copy(createdAt = "garbage").toProfile(host).createdAt)
    }

    @Test
    fun `maps a field with a bad verification time to unverified`() {
        val entity = account().copy(fields = listOf(FieldEntity("a", "b", "never")))
        assertEquals(listOf(ProfileField("a", "b", null)), entity.toProfile(host).fields)
    }

    @Test
    fun `maps the four hidden flags from a pleroma block`() {
        val entity = ApiJson.decodeFromString<AccountEntity>(Fixtures.read("api/account-hidden-pleroma.json"))
        val profile = entity.toProfile(host)
        assertTrue(profile.isFollowersCountHidden)
        assertTrue(profile.isFollowingCountHidden)
        assertTrue(profile.areFollowersHidden)
        assertTrue(profile.areFollowsHidden)
        assertEquals(0, profile.followersCount)
        assertEquals(0, profile.followingCount)
    }

    @Test
    fun `leaves every hidden flag off without a pleroma block`() {
        val entity = ApiJson.decodeFromString<AccountEntity>(Fixtures.read("api/account.json"))
        val profile = entity.toProfile(host)
        assertFalse(profile.isFollowersCountHidden)
        assertFalse(profile.isFollowingCountHidden)
        assertFalse(profile.areFollowersHidden)
        assertFalse(profile.areFollowsHidden)
    }

    @Test
    fun `maps only the flag a pleroma block sets`() {
        val entity = account().copy(pleroma = PleromaAccountEntity(isFollowersCountHidden = true))
        val profile = entity.toProfile(host)
        assertTrue(profile.isFollowersCountHidden)
        assertFalse(profile.isFollowingCountHidden)
        assertFalse(profile.areFollowersHidden)
        assertFalse(profile.areFollowsHidden)
    }
}
