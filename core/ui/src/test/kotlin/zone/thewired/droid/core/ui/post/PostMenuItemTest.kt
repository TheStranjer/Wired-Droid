package zone.thewired.droid.core.ui.post

import zone.thewired.droid.core.model.ConnectedReason
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PostMenuItemTest {
    private val post = SampleData.post("1")
    private val linkEntries = listOf(PostMenuItem.CopyLink, PostMenuItem.Share, PostMenuItem.OpenInBrowser)

    private val authorEntries = listOf(PostMenuItem.MuteAuthor, PostMenuItem.BlockAuthor, PostMenuItem.Report)

    /** A public post that is not marked sensitive. */
    private val unmarked = post.copy(isSensitive = false, visibility = Visibility.Public)

    /** Every moderator's entry. */
    private val moderationEntries =
        listOf(
            PostMenuItem.ModerateSensitive,
            PostMenuItem.ModerateUnsensitive,
            PostMenuItem.ModerateUnlisted,
            PostMenuItem.ModerateFollowersOnly,
            PostMenuItem.ModerateDelete,
        )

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

    /** The entries a moderator gets for [shown]. */
    private fun moderating(
        shown: Post,
        isOwn: Boolean = false,
    ): List<PostMenuItem> = postMenuItems(post = shown, isOwn = isOwn, canEdit = false, canModerate = true)

    @Test
    fun `a moderator gets moderation entries on others' public posts`() {
        val added =
            listOf(
                PostMenuItem.ModerateSensitive,
                PostMenuItem.ModerateUnlisted,
                PostMenuItem.ModerateFollowersOnly,
                PostMenuItem.ModerateDelete,
            )

        assertEquals(linkEntries + authorEntries + added, moderating(unmarked))
    }

    @Test
    fun `a sensitive unlisted post can be unmarked and made followers-only`() {
        val added =
            listOf(
                PostMenuItem.ModerateUnsensitive,
                PostMenuItem.ModerateFollowersOnly,
                PostMenuItem.ModerateDelete,
            )
        val items = moderating(post.copy(isSensitive = true, visibility = Visibility.Unlisted))

        assertEquals(linkEntries + authorEntries + added, items)
    }

    @Test
    fun `a followers-only post can only be marked or deleted`() {
        val added = listOf(PostMenuItem.ModerateSensitive, PostMenuItem.ModerateDelete)
        val items = moderating(unmarked.copy(visibility = Visibility.FollowersOnly))

        assertEquals(linkEntries + authorEntries + added, items)
    }

    @Test
    fun `own posts have no moderation entries`() {
        val items = moderating(unmarked, isOwn = true)

        assertTrue(items.none { it in moderationEntries })
    }

    @Test
    fun `no moderation entries without the capability`() {
        val items = offered(unmarked, isOwn = false)

        assertTrue(items.none { it in moderationEntries })
    }

    @Test
    fun `every moderation entry carries its request and others carry none`() {
        val expected =
            listOf(
                PostModeration.SetSensitive(isSensitive = true),
                PostModeration.SetSensitive(isSensitive = false),
                PostModeration.SetVisibility(visibility = Visibility.Unlisted),
                PostModeration.SetVisibility(visibility = Visibility.FollowersOnly),
                PostModeration.Delete,
            )

        assertEquals(expected, moderationEntries.map { it.moderation })
        assertNull(PostMenuItem.Delete.moderation)
    }
}
