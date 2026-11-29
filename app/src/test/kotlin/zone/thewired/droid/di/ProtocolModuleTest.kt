package zone.thewired.droid.di

import zone.thewired.droid.protocol.activitypub.ActivityPub
import kotlin.test.Test
import kotlin.test.assertEquals

class ProtocolModuleTest {
    @Test
    fun `registers the activitypub protocol`() {
        val http = ProtocolModule.httpClient()
        val registry = ProtocolModule.registry(setOf(ProtocolModule.activityPub(http)))
        assertEquals(setOf(ActivityPub.ID), registry.ids)
        http.close()
    }
}
