package zone.thewired.droid.core.ui.post

import zone.thewired.droid.core.model.ConnectedReason
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PostMenuItemTest {
    private val post = SampleData.post("1")
    private val linkEntries = listOf(PostMenuItem.CopyLink, PostMenuItem.Share, PostMenuItem.OpenInBrowser)

    private val authorEntries = listOf(PostMenuItem.MuteAuthor, PostMenuItem.BlockAuthor, PostMenuItem.Report)

    /** The entries for [shown] on a server that does not edit posts. */
    private fun offered(
        shown: Post = post,
        isOwn: Boolean,
    ): List<PostMenuItem> = postMenuItems(post = shown, isOwn = isOwn, canEdit = false)

    @Test
    fun `others' posts end with report`() {
        assertEquals(PostMenuItem.Report, offered(isOwn = false).last())
    }

    @Test
    fun `own posts have no report`() {
        assertFalse(PostMenuItem.Report in offered(isOwn = true))
    }

    @Test
    fun `others' posts offer mute and block`() {
        assertEquals(linkEntries + authorEntries, offered(isOwn = false))
    }

    @Test
    fun `others' posts without an address still offer mute and block`() {
        assertEquals(authorEntries, offered(post.copy(url = null), isOwn = false))
    }

    @Test
    fun `own posts offer neither`() {
        val items = offered(isOwn = true)

        assertFalse(PostMenuItem.MuteAuthor in items)
        assertFalse(PostMenuItem.BlockAuthor in items)
    }

    @Test
    fun `own posts offer pin before delete`() {
        val expected = linkEntries + listOf(PostMenuItem.Pin, PostMenuItem.Delete)

        assertEquals(expected, offered(isOwn = true))
    }

    @Test
    fun `own pinned posts offer unpin`() {
        val items = offered(post.copy(isPinned = true), isOwn = true)

        assertEquals(linkEntries + listOf(PostMenuItem.Unpin, PostMenuItem.Delete), items)
    }

    @Test
    fun `own direct messages offer no pin`() {
        val items = offered(post.copy(visibility = Visibility.Direct), isOwn = true)

        assertEquals(linkEntries + PostMenuItem.Delete, items)
    }

    @Test
    fun `others' posts offer no pin`() {
        val items = offered(isOwn = false)

        assertFalse(PostMenuItem.Pin in items)
        assertFalse(PostMenuItem.Unpin in items)
    }

    @Test
    fun `others' posts offer no delete`() {
        assertFalse(PostMenuItem.Delete in offered(isOwn = false))
    }

    @Test
    fun `an own post without an address offers only pin and delete`() {
        val items = offered(post.copy(url = null), isOwn = true)

        assertEquals(listOf(PostMenuItem.Pin, PostMenuItem.Delete), items)
    }

    @Test
    fun `own posts offer edit first where the server edits`() {
        val items = postMenuItems(post = post.copy(poll = null), isOwn = true, canEdit = true)

        assertEquals(linkEntries + listOf(PostMenuItem.Edit, PostMenuItem.Pin, PostMenuItem.Delete), items)
    }

    @Test
    fun `no edit without the capability`() {
        assertFalse(PostMenuItem.Edit in offered(post.copy(poll = null), isOwn = true))
    }

    @Test
    fun `no edit for a post with a poll`() {
        assertFalse(PostMenuItem.Edit in postMenuItems(post = post, isOwn = true, canEdit = true))
    }

    @Test
    fun `a post the Connected timeline picked offers show less after its address`() {
        val picked = post.copy(connectedReasons = listOf(ConnectedReason.Followed))

        assertEquals(linkEntries + PostMenuItem.ShowLess + authorEntries, offered(picked, isOwn = false))
    }

    @Test
    fun `other posts offer no show less`() {
        assertFalse(PostMenuItem.ShowLess in offered(isOwn = false))
    }

    @Test
    fun `others' posts offer no edit`() {
        val items = postMenuItems(post = post.copy(poll = null), isOwn = false, canEdit = true)

        assertFalse(PostMenuItem.Edit in items)
    }
}
