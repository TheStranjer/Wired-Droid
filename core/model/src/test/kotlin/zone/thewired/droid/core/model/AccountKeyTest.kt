package zone.thewired.droid.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class AccountKeyTest {
    private val plain = AccountKey(ProtocolId("proto"), ServerAddress("example.social"), "42")
    private val withPort = AccountKey(ProtocolId("proto"), ServerAddress("example.social", 8443), "abc")

    @Test
    fun `storage key joins protocol, origin and user id`() {
        assertEquals("proto https://example.social 42", plain.storageKey)
        assertEquals("proto https://example.social:8443 abc", withPort.storageKey)
    }

    @Test
    fun `parse round-trips the storage key`() {
        assertEquals(plain, AccountKey.parse(plain.storageKey))
        assertEquals(withPort, AccountKey.parse(withPort.storageKey))
    }

    @Test
    fun `parse returns null for malformed keys`() {
        listOf(
            "proto https://example.social",
            "proto https://example.social 42 extra",
            "Bad https://example.social 42",
            "proto http://example.social 42",
            "proto https://example.social/path 42",
            "proto https://example.social ",
            "",
        ).forEach { assertNull(AccountKey.parse(it), it) }
    }

    @Test
    fun `rejects a blank user id`() {
        assertFailsWith<IllegalArgumentException> { AccountKey(ProtocolId("proto"), ServerAddress("a.test"), " ") }
    }

    @Test
    fun `rejects a user id containing whitespace`() {
        assertFailsWith<IllegalArgumentException> { AccountKey(ProtocolId("proto"), ServerAddress("a.test"), "a b") }
    }
}
