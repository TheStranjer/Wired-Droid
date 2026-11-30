package zone.thewired.droid.feature.thread

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.testing.SampleData
import kotlin.time.Instant

/** Posts, threads and times for the thread tests. */
internal object ThreadFixtures {
    /** What a post's favourite count is above its id. */
    private const val FAVOURITES_OFFSET = 100

    /** The moment the screens are drawn at, a day after the sample posts were written. */
    val now: Instant = Instant.fromEpochSeconds(1_700_086_400L)

    /**
     * A plain post with the numeric server id [id] and [content], an answer to [replyToId], by an
     * author without an avatar; its reply and favourite counts differ from every other post's id.
     */
    fun post(
        id: String,
        content: String = "<p>Hello $id</p>",
        replyToId: String? = null,
    ): Post {
        val sample = SampleData.post(id)
        return sample.copy(
            author = sample.author.copy(displayName = "Lain", avatarUrl = null, emojis = emptyList()),
            content = content,
            emojis = emptyList(),
            spoilerText = "",
            isSensitive = false,
            media = emptyList(),
            poll = null,
            reactions = emptyList(),
            replyToId = replyToId,
            repliesCount = id.toInt(),
            favouritesCount = FAVOURITES_OFFSET + id.toInt(),
        )
    }

    /** A thread of two ancestors (1, 2), the focus (3) and three replies: 4 and 6 answer it, 5 answers 4. */
    fun thread(): PostThread =
        PostThread(
            ancestors =
                listOf(
                    post(id = "1", content = "<p>Hello ancestor 1</p>"),
                    post(id = "2", content = "<p>Hello ancestor 2</p>", replyToId = "1"),
                ),
            focus = post(id = "3", content = "<p>Hello focus</p>", replyToId = "2"),
            descendants =
                listOf(
                    post(id = "4", content = "<p>Hello reply 4</p>", replyToId = "3"),
                    post(id = "5", content = "<p>Hello nested 5</p>", replyToId = "4"),
                    post(id = "6", content = "<p>Hello reply 6</p>", replyToId = "3"),
                ),
        )
}
