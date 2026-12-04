package zone.thewired.droid.core.ui.post

import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PostMenuItemTest {
    private val post = SampleData.post("1")
    private val linkEntries = listOf(PostMenuItem.CopyLink, PostMenuItem.Share, PostMenuItem.OpenInBrowser)

    private val authorEntries = listOf(PostMenuItem.MuteAuthor, PostMenuItem.BlockAuthor, PostMenuItem.Report)

    @Test
    fun `others' posts end with report`() {
        assertEquals(PostMenuItem.Report, postMenuItems(post = post, isOwn = false).last())
    }

    @Test
    fun `own posts have no report`() {
        assertFalse(PostMenuItem.Report in postMenuItems(post = post, isOwn = true))
    }

    @Test
    fun `others' posts offer mute and block`() {
        assertEquals(linkEntries + authorEntries, postMenuItems(post = post, isOwn = false))
    }

    @Test
    fun `others' posts without an address still offer mute and block`() {
        assertEquals(authorEntries, postMenuItems(post = post.copy(url = null), isOwn = false))
    }

    @Test
    fun `own posts offer neither`() {
        val items = postMenuItems(post = post, isOwn = true)

        assertFalse(PostMenuItem.MuteAuthor in items)
        assertFalse(PostMenuItem.BlockAuthor in items)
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
