package zone.thewired.droid.core.testing

import kotlin.test.Test
import kotlin.test.assertEquals

class SampleDataTest {
    @Test
    fun `a sample listen is by the sample author and dated like the sample post`() {
        val listen = SampleData.scrobble()
        val other = SampleData.scrobble("s2", "Twilight")

        assertEquals("s1", listen.id)
        assertEquals("Duvet", listen.title)
        assertEquals(SampleData.author(), listen.account)
        assertEquals(SampleData.post().createdAt, listen.createdAt)
        assertEquals("s2", other.id)
        assertEquals("Twilight", other.title)
    }

    @Test
    fun `sample data builders agree with each other`() {
        val author = SampleData.author("42")
        val post = SampleData.post("9", author)

        assertEquals("42", author.id)
        assertEquals("user42", author.handle.user)
        assertEquals(author, post.author)
        assertEquals("9", post.id)
        assertEquals("9", post.timelineKey)
        assertEquals(SampleData.post(), SampleData.post())
        assertEquals(SampleData.author("1"), SampleData.post().author)
        assertEquals(SampleData.accountKey().server.host, author.handle.host)
        assertEquals(SampleData.accountKey(), SampleData.accountKey())
    }
}
