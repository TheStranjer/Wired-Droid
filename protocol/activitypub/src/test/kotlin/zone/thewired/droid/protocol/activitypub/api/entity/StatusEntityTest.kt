package zone.thewired.droid.protocol.activitypub.api.entity

import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StatusEntityTest {
    private fun status(name: String): StatusEntity =
        ApiJson.decodeFromString<StatusEntity>(Fixtures.read("api/$name.json"))

    @Test
    fun `reads a plain public status and ignores unknown keys`() {
        val status = status("status-plain")
        assertEquals("111222333444555666", status.id)
        assertEquals("https://wired.example/users/ada/statuses/111222333444555666", status.uri)
        assertEquals("https://wired.example/@ada/111222333444555666", status.url)
        assertEquals("2026-11-20T09:15:30.000Z", status.createdAt)
        assertNull(status.editedAt)
        assertEquals("ada", status.account.username)
        assertEquals("109301234567890123", status.account.id)
        assertTrue(status.content.contains("""class="u-url mention""""))
        assertTrue(status.content.contains("""rel="tag""""))
        assertEquals("", status.spoilerText)
        assertFalse(status.isSensitive)
        assertEquals("public", status.visibility)
        assertEquals(emptyList(), status.mediaAttachments)
        assertNull(status.poll)
        assertNull(status.reblog)
    }

    @Test
    fun `reads mentions, tags and emojis of a plain status`() {
        val status = status("status-plain")
        val mention =
            MentionEntity(
                id = "109301234567890456",
                username = "bob",
                acct = "bob",
                url = "https://wired.example/@bob",
            )
        assertEquals(listOf(mention), status.mentions)
        assertEquals(listOf(TagEntity(name = "kotlin", url = "https://wired.example/tags/kotlin")), status.tags)
        assertEquals(listOf("blobcat"), status.emojis.map { it.shortcode })
        assertEquals("https://wired.example/system/emojis/blobcat.png", status.emojis.single().url)
        assertEquals("https://wired.example/system/emojis/blobcat_static.png", status.emojis.single().staticUrl)
    }

    @Test
    fun `reads the reply and interaction state of a plain status`() {
        val status = status("status-plain")
        assertEquals("111222333444555000", status.inReplyToId)
        assertEquals("109301234567890456", status.inReplyToAccountId)
        assertEquals(2, status.repliesCount)
        assertEquals(5, status.reblogsCount)
        assertEquals(17, status.favouritesCount)
        assertTrue(status.isFavourited)
        assertFalse(status.isReblogged)
        assertFalse(status.isBookmarked)
    }

    @Test
    fun `reads a content warning, sensitivity and edit time`() {
        val status = status("status-media-poll")
        assertEquals("food, lunch", status.spoilerText)
        assertTrue(status.isSensitive)
        assertEquals("unlisted", status.visibility)
        assertEquals("2026-11-21T18:05:00.000Z", status.editedAt)
        assertTrue(status.isBookmarked)
        assertNull(status.inReplyToId)
        assertNull(status.inReplyToAccountId)
    }

    @Test
    fun `reads media with and without meta`() {
        val media = status("status-media-poll").mediaAttachments
        assertEquals(2, media.size)
        val first = media[0]
        assertEquals("222000000000000001", first.id)
        assertEquals("image", first.type)
        assertEquals("https://wired.example/system/media/original/lunch1.jpg", first.url)
        assertEquals("https://wired.example/system/media/small/lunch1.jpg", first.previewUrl)
        assertNull(first.remoteUrl)
        assertEquals("A bowl of ramen with a soft egg.", first.description)
        assertEquals("LEHV6nWB2yk8pyo0adR*.7kCMdnj", first.blurhash)
        assertEquals(MediaSizeEntity(width = 1600, height = 1200), first.meta?.original)
        val second = media[1]
        assertEquals("https://remote.example/media/lunch2.jpg", second.remoteUrl)
        assertNull(second.description)
        assertNull(second.blurhash)
        assertNull(second.meta)
    }

    @Test
    fun `reads an open multiple-choice poll with a hidden tally`() {
        val poll = assertNotNull(status("status-media-poll").poll)
        assertEquals("333000000000000001", poll.id)
        assertEquals("2026-11-28T18:00:00.000Z", poll.expiresAt)
        assertFalse(poll.isExpired)
        assertTrue(poll.isMultiple)
        assertEquals(12, poll.votesCount)
        assertEquals(9, poll.votersCount)
        assertTrue(poll.hasVoted)
        assertEquals(listOf(0, 2), poll.ownVotes)
        assertEquals(emptyList(), poll.emojis)
        assertEquals(
            listOf(
                PollOptionEntity(title = "Ramen", votesCount = 7),
                PollOptionEntity(title = "Pho", votesCount = null),
                PollOptionEntity(title = "Udon", votesCount = 5),
            ),
            poll.options,
        )
    }

    @Test
    fun `defaults a poll with only an id`() {
        val poll = ApiJson.decodeFromString<PollEntity>("""{"id":"p"}""")
        assertEquals(PollEntity(id = "p"), poll)
        assertNull(poll.expiresAt)
        assertNull(poll.votersCount)
        assertEquals(0, poll.votesCount)
        assertEquals(emptyList(), poll.options)
    }

    @Test
    fun `reads a boost wrapper with its nested status and author`() {
        val wrapper = status("status-reblog")
        assertEquals("111222333444555888", wrapper.id)
        assertNull(wrapper.url)
        assertEquals("ada", wrapper.account.acct)
        assertEquals("", wrapper.content)
        val inner = assertNotNull(wrapper.reblog)
        assertEquals("444555666777888999", inner.id)
        assertEquals("https://social.example/@grace/444555666777888999", inner.url)
        assertEquals("<p>It is easier to ask forgiveness than permission.</p>", inner.content)
        assertEquals("109777888999000111", inner.account.id)
        assertEquals("grace", inner.account.username)
        assertEquals("grace@social.example", inner.account.acct)
        assertEquals("Grace Hopper", inner.account.displayName)
        assertEquals(9001, inner.account.followersCount)
        assertEquals(8, inner.repliesCount)
        assertEquals(40, inner.reblogsCount)
        assertEquals(130, inner.favouritesCount)
        assertTrue(inner.isReblogged)
        assertNull(inner.reblog)
    }

    @Test
    fun `falls back to every default for a minimal status`() {
        val status = status("status-minimal")
        assertEquals("555", status.id)
        assertEquals("2026-11-23T12:00:00.000Z", status.createdAt)
        assertEquals(AccountEntity(id = "7", username = "min", acct = "min@small.example"), status.account)
        assertEquals("", status.uri)
        assertNull(status.url)
        assertNull(status.editedAt)
        assertEquals("", status.content)
        assertEquals("", status.spoilerText)
        assertFalse(status.isSensitive)
        assertEquals("public", status.visibility)
        assertEquals(emptyList(), status.mediaAttachments)
        assertNull(status.poll)
        assertEquals(emptyList(), status.mentions)
        assertEquals(emptyList(), status.tags)
        assertEquals(emptyList(), status.emojis)
        assertNull(status.inReplyToId)
        assertNull(status.inReplyToAccountId)
        assertEquals(0, status.repliesCount)
        assertEquals(0, status.reblogsCount)
        assertEquals(0, status.favouritesCount)
        assertFalse(status.isFavourited)
        assertFalse(status.isReblogged)
        assertFalse(status.isBookmarked)
        assertNull(status.reblog)
    }
}
