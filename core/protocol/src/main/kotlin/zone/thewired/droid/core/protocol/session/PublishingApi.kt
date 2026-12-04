package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.Post
import kotlin.time.Instant

/**
 * Writing and editing posts, attaching files and voting.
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

    /** The post [postId] as its author typed it, for editing. */
    public suspend fun source(postId: String): Outcome<PostSource>

    /** Replaces the post [postId] with [edit]; answers the post as it is afterwards. */
    public suspend fun edit(
        postId: String,
        edit: PostEdit,
    ): Outcome<Post>

    /** Uploads [media] so a draft can attach it by id. */
    public suspend fun upload(media: MediaUpload): Outcome<MediaAttachment>

    /**
     * The file [mediaId], uploaded but not yet attached to a post, as the server has it now; its url is empty
     * while the server is still processing it (see [isProcessed]).
     */
    public suspend fun media(mediaId: String): Outcome<MediaAttachment>

    /** Sets the description of the file [mediaId], uploaded but not yet attached to a post, to [description]. */
    public suspend fun describeMedia(
        mediaId: String,
        description: String,
    ): Outcome<MediaAttachment>

    /** Votes for the options at the indexes [choices] in the poll [pollId]. */
    public suspend fun vote(
        pollId: String,
        choices: List<Int>,
    ): Outcome<Poll>
}
