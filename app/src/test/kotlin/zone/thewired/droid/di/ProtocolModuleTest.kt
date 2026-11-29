package zone.thewired.droid.di

import io.ktor.client.request.get
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.protocol.activitypub.ActivityPub
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ProtocolModuleTest {
    @Test
    fun `registers the activitypub protocol`() {
        val http = ProtocolModule.httpClient()
        val registry = ProtocolModule.registry(setOf(ProtocolModule.activityPub(http)))
        assertEquals(setOf(ActivityPub.ID), registry.ids)
        http.close()
    }

    @Test
    fun `builds the engine with the dev dns on the first request`() =
        runTest {
            val http = ProtocolModule.httpClient()
            assertFailsWith<IOException> { http.get("http://localhost:1/") }
            http.close()
        }
}
