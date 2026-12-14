package zone.thewired.droid.core.testing

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.session.FakeTimelineApi
import kotlin.test.Test
import kotlin.test.assertEquals

/** The behaviour of [FakeTimelineApi]. */
class FakeTimelineApiTest {
    @Test
    fun `posts by id answer what the test set and record the ids`() =
        runTest {
            val timelines = FakeTimelineApi()
            val unsupported = Outcome.Failure(SessionError.Unsupported(capability = null))
            assertEquals(unsupported, timelines.posts(listOf("1", "2")))

            timelines.posts = { Outcome.Success(emptyList()) }

            assertEquals(Outcome.Success(emptyList()), timelines.posts(listOf("3")))
            assertEquals(listOf("posts 1,2", "posts 3"), timelines.calls)
        }
}
