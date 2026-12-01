package zone.thewired.droid.feature.notifications

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.PollOption
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.testing.SampleData
import kotlin.time.Instant

/** The titles [NotificationFixtures.poll] gives its options. */
private val OPTION_TITLES: List<String> = listOf("yes", "no", "maybe")

/** Notifications, posts and times for the notifications tests. */
internal object NotificationFixtures {
    /** The moment the screens are drawn at, a day after the sample notifications happened. */
    val now: Instant = Instant.fromEpochSeconds(1_700_086_400L)

    /** A plain post with the server id [id] and [content], by an author without an avatar, media or poll. */
    fun post(
        id: String = "1",
        content: String = "<p>Hello notification $id</p>",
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

    /** The account that causes the notifications: "Iwakura", without an avatar. */
    fun actor(displayName: String = "Iwakura"): Author =
        SampleData.author("7").copy(displayName = displayName, avatarUrl = null, emojis = emptyList())

    /** A notification of [type] with the id [id], caused by [actor], about [post] and, maybe, [reaction]. */
    fun notification(
        type: NotificationType,
        id: String = "n-$type",
        actor: Author = actor(),
        post: Post? = post(),
        reaction: Reaction? = null,
    ): Notification =
        Notification(
            id = id,
            type = type,
            createdAt = Instant.fromEpochSeconds(1_700_000_000L),
            account = actor,
            post = post,
            reaction = reaction,
        )

    /** An ended poll whose options have the votes [votes], in order, named "yes", "no" and so on. */
    fun poll(votes: List<Int?>): Poll =
        Poll(
            id = "p1",
            options = votes.mapIndexed { index, count -> PollOption(title = OPTION_TITLES[index], votesCount = count) },
            expiresAt = null,
            isExpired = true,
            isMultipleChoice = false,
            votesCount = votes.sumOf { it ?: 0 },
            votersCount = null,
            ownVotes = emptyList(),
            hasVoted = false,
        )

    /** The emoji reaction "🔥", used once, not by the account. */
    fun reaction(): Reaction = Reaction(emoji = "🔥", url = null, count = 1, isMine = false)

    /** The custom emoji reaction "wiredcat", whose bare shortcode is the emoji and whose image is at a URL. */
    fun customReaction(): Reaction =
        Reaction(emoji = "wiredcat", url = "https://x.example/wiredcat.png", count = 1, isMine = false)
}
