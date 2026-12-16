package zone.thewired.droid.core.testing.session

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeEmojiApiTest {
    private val unsupported = Outcome.Failure(SessionError.Unsupported(capability = null))
    private val api = FakeEmojiApi()

    @Test
    fun `remoteEmojis records the call and a test can answer it`() =
        runTest {
            assertEquals(unsupported, api.remoteEmojis(null))

            val page = Page<CustomEmoji>(items = emptyList(), next = null, previous = null)
            api.remoteEmojis = { Outcome.Success(page) }

            assertEquals(Outcome.Success(page), api.remoteEmojis(Cursor("max_id=1")))
            assertEquals(listOf("remoteEmojis", "remoteEmojis"), api.calls)
        }
}
