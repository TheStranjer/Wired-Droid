package zone.thewired.droid.protocol.activitypub.api.entity

import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AccountEntityTest {
    private val account = ApiJson.decodeFromString<AccountEntity>(Fixtures.read("api/account.json"))

    @Test
    fun `reads identity and profile fields`() {
        assertEquals("109301234567890123", account.id)
        assertEquals("ada", account.username)
        assertEquals("ada", account.acct)
        assertEquals("Ada :wave:", account.displayName)
        assertTrue(account.isLocked)
        assertFalse(account.isBot)
        assertEquals("2022-11-03T00:00:00.000Z", account.createdAt)
        assertEquals("<p>Writes compilers and bad puns.</p>", account.note)
        assertEquals("https://wired.example/@ada", account.url)
        assertEquals("https://wired.example/system/accounts/avatars/109/301/ada.png", account.avatar)
        assertEquals("https://wired.example/system/accounts/avatars/109/301/ada_static.png", account.avatarStatic)
        assertEquals("https://wired.example/system/accounts/headers/109/301/ada.png", account.header)
    }

    @Test
    fun `reads all counts`() {
        assertEquals(1204, account.followersCount)
        assertEquals(311, account.followingCount)
        assertEquals(5678, account.statusesCount)
    }

    @Test
    fun `reads emojis`() {
        val expected =
            EmojiEntity(
                shortcode = "wave",
                url = "https://wired.example/system/emojis/wave.png",
                staticUrl = "https://wired.example/system/emojis/wave_static.png",
            )
        assertEquals(listOf(expected), account.emojis)
    }

    @Test
    fun `reads a verified and an unverified field`() {
        assertEquals(2, account.fields.size)
        val verified = account.fields[0]
        assertEquals("Website", verified.name)
        assertEquals("""<a href="https://ada.example" rel="me">ada.example</a>""", verified.value)
        assertEquals("2024-03-01T12:30:00.000+00:00", verified.verifiedAt)
        val plain = account.fields[1]
        assertEquals("Pronouns", plain.name)
        assertEquals("she/her", plain.value)
        assertNull(plain.verifiedAt)
    }

    @Test
    fun `falls back to defaults for an account with only its identity`() {
        val bare = ApiJson.decodeFromString<AccountEntity>("""{"id":"1","username":"u","acct":"u@x.test"}""")
        assertEquals(AccountEntity(id = "1", username = "u", acct = "u@x.test"), bare)
        assertEquals("", bare.displayName)
        assertFalse(bare.isLocked)
        assertFalse(bare.isBot)
        assertEquals("", bare.avatar)
        assertEquals("", bare.avatarStatic)
        assertEquals("", bare.header)
        assertEquals("", bare.note)
        assertEquals("", bare.url)
        assertEquals("", bare.createdAt)
        assertEquals(0, bare.followersCount)
        assertEquals(0, bare.followingCount)
        assertEquals(0, bare.statusesCount)
        assertEquals(emptyList(), bare.emojis)
        assertEquals(emptyList(), bare.fields)
    }

    @Test
    fun `reads the fqn when the server sends it and defaults it when absent`() {
        val json = """{"id":"1","username":"erin","acct":"erin","fqn":"erin@pleroma.test"}"""
        assertEquals("erin@pleroma.test", ApiJson.decodeFromString<AccountEntity>(json).fqn)
        assertEquals("", account.fqn)
    }

    @Test
    fun `defaults an emoji without a static url`() {
        val emoji = ApiJson.decodeFromString<EmojiEntity>("""{"shortcode":"a","url":"https://x.test/a.png"}""")
        assertEquals("", emoji.staticUrl)
    }
}
