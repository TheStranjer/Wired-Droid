package zone.thewired.droid.navigation

import zone.thewired.droid.feature.compose.ComposeStart
import zone.thewired.droid.navigation.entries.toStart
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the Compose destination's key hands the composer to start from. */
class ComposeEntryTest {
    @Test
    fun `the key becomes the composer's start`() {
        val key = Compose(account = "a", replyToId = "7", quoteId = "q", isDirect = true, mention = "@x@y.z")
        val expected = ComposeStart(replyToId = "7", quoteId = "q", isDirect = true, mention = "@x@y.z")
        assertEquals(expected, key.toStart())
    }

    @Test
    fun `the edit key becomes an edit start`() {
        assertEquals(ComposeStart(editId = "9"), Compose("a", editId = "9").toStart())
    }

    @Test
    fun `a bare key starts a new post`() {
        assertEquals(ComposeStart(), Compose("a").toStart())
    }
}
