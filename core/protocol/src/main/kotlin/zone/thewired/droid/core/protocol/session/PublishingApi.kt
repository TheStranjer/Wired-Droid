package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.Post

/**
 * Writing posts, attaching files and voting.
 */
public interface PublishingApi {
    /** Publishes [draft] and returns the new post. */
    public suspend fun publish(draft: PostDraft): Outcome<Post>

    /** Deletes the post [postId]. */
    public suspend fun delete(postId: String): Outcome<Unit>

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
