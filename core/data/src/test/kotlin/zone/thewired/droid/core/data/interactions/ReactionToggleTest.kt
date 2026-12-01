package zone.thewired.droid.core.data.interactions

import zone.thewired.droid.core.model.Reaction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReactionToggleTest {
    private val fire = Reaction(emoji = "🔥", url = null, count = 2, isMine = false)
    private val blob = Reaction(emoji = "blob", url = "https://x.test/blob.png", count = 1, isMine = false)

    @Test
    fun `adds a new reaction at the end`() {
        val result = listOf(fire).toggled(emoji = "blob", url = "https://x.test/blob.png")
        assertEquals(listOf(fire, blob.copy(isMine = true)), result)
    }

    @Test
    fun `adds the reader to someone else's reaction`() {
        val result = listOf(fire, blob).toggled(emoji = "🔥", url = null)
        assertEquals(listOf(fire.copy(count = 3, isMine = true), blob), result)
    }

    @Test
    fun `takes back the reader's reaction and lowers the count`() {
        val mine = fire.copy(isMine = true)
        assertEquals(listOf(fire.copy(count = 1)), listOf(mine).toggled(emoji = "🔥", url = null))
    }

    @Test
    fun `drops the reaction when the reader was the only one`() {
        val mine = blob.copy(isMine = true)
        assertEquals(listOf(fire), listOf(fire, mine).toggled(emoji = "blob", url = mine.url))
    }

    @Test
    fun `keeps the order of the other reactions`() {
        val mine = blob.copy(isMine = true)
        val other = Reaction(emoji = "👍", url = null, count = 4, isMine = false)
        assertEquals(
            listOf(fire, mine.copy(count = 2), other).map { it.emoji },
            listOf(fire, mine.copy(isMine = false), other).toggled(emoji = "blob", url = mine.url).map { it.emoji },
        )
    }

    @Test
    fun `tells whether the reader's reaction is present`() {
        assertTrue(listOf(fire.copy(isMine = true)).hasMine("🔥"))
        assertFalse(listOf(fire).hasMine("🔥"))
        assertFalse(listOf(fire).hasMine("blob"))
    }
}
