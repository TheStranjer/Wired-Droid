package zone.thewired.droid.core.ui.post

import zone.thewired.droid.core.model.Visibility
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
    fun `own posts offer pin before delete`() {
        val expected = linkEntries + listOf(PostMenuItem.Pin, PostMenuItem.Delete)

        assertEquals(expected, postMenuItems(post = post, isOwn = true))
    }

    @Test
    fun `own pinned posts offer unpin`() {
        val items = postMenuItems(post = post.copy(isPinned = true), isOwn = true)

        assertEquals(linkEntries + listOf(PostMenuItem.Unpin, PostMenuItem.Delete), items)
    }

    @Test
    fun `own direct messages offer no pin`() {
        val items = postMenuItems(post = post.copy(visibility = Visibility.Direct), isOwn = true)

        assertEquals(linkEntries + PostMenuItem.Delete, items)
    }

    @Test
    fun `others' posts offer no pin`() {
        val items = postMenuItems(post = post, isOwn = false)

        assertFalse(PostMenuItem.Pin in items)
        assertFalse(PostMenuItem.Unpin in items)
    }

    @Test
    fun `others' posts offer no delete`() {
        assertFalse(PostMenuItem.Delete in postMenuItems(post = post, isOwn = false))
    }

    @Test
    fun `an own post without an address offers only pin and delete`() {
        val items = postMenuItems(post = post.copy(url = null), isOwn = true)

        assertEquals(listOf(PostMenuItem.Pin, PostMenuItem.Delete), items)
    }
}
