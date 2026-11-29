package zone.thewired.droid.core.logging

import kotlin.test.Test
import kotlin.test.assertEquals

class RedactionTest {
    @Test
    fun `redacts an authorization header`() {
        assertEquals(
            "Authorization: Bearer [redacted]",
            Redaction.redact("Authorization: Bearer abc.def-123"),
        )
    }

    @Test
    fun `redacts a bearer token on its own and keeps the text after it`() {
        assertEquals("sent Bearer [redacted] twice", Redaction.redact("sent Bearer abc123 twice"))
    }

    @Test
    fun `redacts an authorization header in mixed case`() {
        assertEquals("authorization: BEARER [redacted]", Redaction.redact("authorization: BEARER s3cret"))
    }

    @Test
    fun `redacts each secret query parameter`() {
        listOf("access_token", "code", "client_secret", "code_verifier", "password").forEach { name ->
            assertEquals("$name=[redacted]", Redaction.redact("$name=hunter2"), name)
        }
    }

    @Test
    fun `redacts query parameters in mixed case`() {
        assertEquals("ACCESS_TOKEN=[redacted]", Redaction.redact("ACCESS_TOKEN=abc"))
    }

    @Test
    fun `keeps the other parameters of a url intact`() {
        assertEquals(
            "https://example.test/oauth?a=1&code=[redacted]&state=xyz",
            Redaction.redact("https://example.test/oauth?a=1&code=s3cret&state=xyz"),
        )
    }

    @Test
    fun `stops a query value at whitespace and quotes`() {
        assertEquals("""GET "x?password=[redacted]" ok""", Redaction.redact("""GET "x?password=abc" ok"""))
        assertEquals("password=[redacted] next", Redaction.redact("password=abc next"))
    }

    @Test
    fun `leaves parameters that only end like a secret name alone`() {
        assertEquals("status_code=500", Redaction.redact("status_code=500"))
        assertEquals("code=", Redaction.redact("code="))
    }

    @Test
    fun `redacts json members and keeps the rest`() {
        val body = """{"access_token":"abc","token_type":"Bearer","refresh_token": "d\"ef","scope":"read"}"""
        assertEquals(
            """{"access_token":"[redacted]","token_type":"Bearer","refresh_token": "[redacted]","scope":"read"}""",
            Redaction.redact(body),
        )
    }

    @Test
    fun `redacts every secret json member`() {
        listOf("access_token", "refresh_token", "client_secret", "code_verifier", "password").forEach { name ->
            assertEquals("""{"$name":"[redacted]"}""", Redaction.redact("""{"$name":"v"}"""), name)
        }
        assertEquals("""{"Password":"[redacted]"}""", Redaction.redact("""{"Password":"v"}"""))
    }

    @Test
    fun `redacts a websocket protocol header`() {
        assertEquals(
            listOf("Sec-WebSocket-Protocol: [redacted]", "Host: a.test").joinToString(separator = "\n"),
            Redaction.redact(
                listOf("Sec-WebSocket-Protocol: tok, other", "Host: a.test").joinToString(separator = "\n"),
            ),
        )
        assertEquals("sec-websocket-protocol:[redacted]", Redaction.redact("sec-websocket-protocol:abc"))
    }

    @Test
    fun `leaves text without secrets unchanged`() {
        val text = "GET https://example.test/api/v1/timelines/home?limit=20 -> 200 in 31 ms"
        assertEquals(text, Redaction.redact(text))
        assertEquals("", Redaction.redact(""))
    }
}
