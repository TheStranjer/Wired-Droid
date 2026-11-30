package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.testing.SampleData
import kotlin.time.Instant

/** Posts and times for the timeline tests. */
internal object TimelineFixtures {
    /** The moment the screens are drawn at, a day after the sample posts were written. */
    val now: Instant = Instant.fromEpochSeconds(1_700_086_400L)

    /** A plain post with the server id [id] and [content], by an author without an avatar, without media or poll. */
    fun post(
        id: String = "1",
        content: String = "<p>Hello timeline $id</p>",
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
        )
    }
}
