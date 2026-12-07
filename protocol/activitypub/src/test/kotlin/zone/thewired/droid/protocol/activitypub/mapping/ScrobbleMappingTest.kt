package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.ScrobbleEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ScrobbleMappingTest {
    private fun sourceOf(extra: String): String? {
        val json = """{"id":"1","account":{"id":"2","username":"erin","acct":"erin"}$extra}"""
        return ApiJson.decodeFromString<ScrobbleEntity>(json).toScrobble("example.social").source
    }

    @Test
    fun `keeps the app a listen was played in`() {
        assertEquals("Spotify", sourceOf(""","source":"Spotify""""))
    }

    @Test
    fun `a blank, null or absent app is none`() {
        assertNull(sourceOf(""","source":" """"))
        assertNull(sourceOf(""","source":null"""))
        assertNull(sourceOf(""))
    }

    @Test
    fun `reads a length under ten thousand as seconds and a zero or negative one as unknown`() {
        assertNull(lengthMillisOf(null))
        assertNull(lengthMillisOf(0))
        assertNull(lengthMillisOf(-5))
        assertEquals(374_000L, lengthMillisOf(374))
        assertEquals(9_999_000L, lengthMillisOf(9_999))
        assertEquals(10_000L, lengthMillisOf(10_000))
        assertEquals(243_000L, lengthMillisOf(243_000))
    }

    @Test
    fun `maps a length in seconds to milliseconds`() {
        val json = """{"id":"1","account":{"id":"2","username":"erin","acct":"erin"},"length":374}"""
        val scrobble = ApiJson.decodeFromString<ScrobbleEntity>(json).toScrobble("example.social")
        assertEquals(374_000L, scrobble.lengthMillis)
    }
}
