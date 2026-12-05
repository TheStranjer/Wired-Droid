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
}
