package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.Post
import kotlin.time.Instant

/**
 * Writing posts, attaching files and voting.
 */
public interface PublishingApi {
    /** Publishes [draft] and returns the new post. */
    public suspend fun publish(draft: PostDraft): Outcome<Post>

    /** Has the server publish [draft] at [at] instead of now, and returns the schedule. */
    public suspend fun schedule(
        draft: PostDraft,
        at: Instant,
    ): Outcome<ScheduledPost>

    /** Deletes the post [postId]. */
    public suspend fun delete(postId: String): Outcome<Unit>

    /** Uploads [media] so a draft can attach it by id. */
    public suspend fun upload(media: MediaUpload): Outcome<MediaAttachment>

    /** Votes for the options at the indexes [choices] in the poll [pollId]. */
    public suspend fun vote(
        pollId: String,
        choices: List<Int>,
    ): Outcome<Poll>
}
