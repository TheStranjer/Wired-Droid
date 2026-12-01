package zone.thewired.droid.feature.search

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.testing.SampleData
import kotlin.time.Instant

/** Posts, accounts and times for the search tests. */
internal object SearchFixtures {
    /** The moment the screens are drawn at, a day after the sample posts were written. */
    val now: Instant = Instant.fromEpochSeconds(1_700_086_400L)

    /** The emoji `:blob-cat:`, which names in the tests use. */
    val blobCat: CustomEmoji = CustomEmoji(shortcode = "blob-cat", url = "https://wired.test/blob-cat.png")

    /** An account with the server id [id] and the display name [name], without an avatar. */
    fun account(
        id: String = "1",
        name: String = "Lain $id",
        emojis: List<CustomEmoji> = emptyList(),
    ): Author = SampleData.author(id).copy(displayName = name, avatarUrl = null, emojis = emojis)

    /** A plain post with the server id [id], by an author without an avatar, without media or poll. */
    fun post(id: String = "1"): Post {
        val sample = SampleData.post(id)
        return sample.copy(
            author = account(id = "9", name = "Navi"),
            content = "<p>Hello search $id</p>",
            emojis = emptyList(),
            spoilerText = "",
            isSensitive = false,
            media = emptyList(),
            poll = null,
            reactions = emptyList(),
        )
    }

    /** Results with one account, two hashtags and one post. */
    fun results(): SearchResults =
        SearchResults(accounts = listOf(account()), posts = listOf(post()), hashtags = listOf("wired", "lain"))

    /** Results with nothing in them. */
    fun nothing(): SearchResults = SearchResults(accounts = emptyList(), posts = emptyList(), hashtags = emptyList())
}
