package zone.thewired.droid.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class ReactionTest {
    private fun reaction(emoji: String) = Reaction(emoji = emoji, url = null, count = 3, isMine = false)

    @Test
    fun `a remote custom emoji is spoken without its host`() {
        val remote = Reaction(emoji = "foxtan@poster.place", url = "https://p/f.png", count = 3, isMine = false)

        assertEquals("foxtan", remote.spokenName)
    }

    @Test
    fun `local custom and unicode emoji are spoken as they are`() {
        assertEquals("blobcat", reaction("blobcat").spokenName)
        assertEquals("🔥", reaction("🔥").spokenName)
    }
}
