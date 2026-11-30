package zone.thewired.droid.core.data.streaming

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class StreamingModuleTest {
    @Test
    fun `provides a hub that is empty for an account without a session`() =
        runTest {
            val hub = StreamingModule.streamHub(sessions = SessionProvider { null }, scope = backgroundScope)
            val received = mutableListOf<StreamEvent>()
            backgroundScope.launch { hub.events(SampleData.accountKey()).collect { received += it } }
            runCurrent()
            assertEquals(emptyList(), received)
        }
}
