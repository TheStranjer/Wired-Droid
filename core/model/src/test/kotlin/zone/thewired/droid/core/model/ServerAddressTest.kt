package zone.thewired.droid.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ServerAddressTest {
    @Test
    fun `parses a bare host`() {
        assertEquals(ServerAddress("example.social"), ServerAddress.parse("example.social"))
    }

    @Test
    fun `parses an https url with a trailing slash and surrounding space`() {
        assertEquals(ServerAddress("example.social"), ServerAddress.parse("  https://example.social/ "))
    }

    @Test
    fun `lowercases the host and keeps the port`() {
        assertEquals(ServerAddress("example.social", 8443), ServerAddress.parse("Example.Social:8443"))
    }

    @Test
    fun `rejects plain http, paths, user info, bad ports and bad hosts`() {
        listOf(
            "http://example.social",
            "example.social/about",
            "me@example.social",
            "example.social:http",
            "example.social:0",
            "example.social:70000",
            "-bad.example",
            "",
        ).forEach { input -> assertNull(ServerAddress.parse(input), input) }
    }

    @Test
    fun `builds the origin with and without a port`() {
        assertEquals("https://example.social", ServerAddress("example.social").origin)
        assertEquals("https://example.social:8443", ServerAddress("example.social", 8443).origin)
    }

    @Test
    fun `refuses invalid values in the constructor`() {
        assertFailsWith<IllegalArgumentException> { ServerAddress("Example.Social") }
        assertFailsWith<IllegalArgumentException> { ServerAddress("example.social", 0) }
    }
}
