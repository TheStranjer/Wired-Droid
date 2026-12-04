package zone.thewired.droid.core.ui.post

import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PostMenuItemTest {
    private val post = SampleData.post("1")
    private val linkEntries = listOf(PostMenuItem.CopyLink, PostMenuItem.Share, PostMenuItem.OpenInBrowser)

    @Test
    fun `a post with an address offers copy, share and browser`() {
        assertEquals(linkEntries, postMenuItems(post = post, isOwn = false))
    }

    @Test
    fun `a post without an address offers nothing`() {
        assertEquals(emptyList(), postMenuItems(post = post.copy(url = null), isOwn = false))
    }

    @Test
    fun `own posts offer delete last`() {
        assertEquals(linkEntries + PostMenuItem.Delete, postMenuItems(post = post, isOwn = true))
    }

    @Test
    fun `others' posts offer no delete`() {
        assertFalse(PostMenuItem.Delete in postMenuItems(post = post, isOwn = false))
    }

    @Test
    fun `an own post without an address offers only delete`() {
        assertEquals(listOf(PostMenuItem.Delete), postMenuItems(post = post.copy(url = null), isOwn = true))
    }
}
