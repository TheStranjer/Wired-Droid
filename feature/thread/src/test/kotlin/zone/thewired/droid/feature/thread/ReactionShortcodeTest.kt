package zone.thewired.droid.feature.thread

import zone.thewired.droid.core.model.Reaction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReactionShortcodeTest {
    private fun reaction(
        emoji: String,
        url: String?,
    ) = Reaction(emoji = emoji, url = url, count = 1, isMine = false)

    @Test
    fun `writes a local custom emoji between colons`() {
        assertEquals(":blobcat:", reaction("blobcat", "https://wired.test/blobcat.png").shownShortcode())
    }

    @Test
    fun `keeps the host of a remote custom emoji`() {
        assertEquals(":foxtan@poster.place:", reaction("foxtan@poster.place", "https://p/f.png").shownShortcode())
    }

    @Test
    fun `names no Unicode emoji`() {
        assertNull(reaction("🔥", null).shownShortcode())
    }
}
