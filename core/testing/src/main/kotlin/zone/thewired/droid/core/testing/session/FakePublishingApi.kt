package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostDraft
import zone.thewired.droid.core.protocol.session.PostEdit
import zone.thewired.droid.core.protocol.session.PostSource
import zone.thewired.droid.core.protocol.session.PublishingApi
import zone.thewired.droid.core.protocol.session.ScheduledPost
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED
import kotlin.time.Instant

/** A [PublishingApi] whose answers a test sets and whose calls it can read back. */
public class FakePublishingApi : PublishingApi {
    /** Every call so far, e.g. `delete 7`; an upload is logged by its file name. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [publish]. */
    public var publish: suspend (PostDraft) -> Outcome<Post> = { UNSUPPORTED }

    /** The answer to [schedule]. */
    public var schedule: suspend (PostDraft, Instant) -> Outcome<ScheduledPost> = { _, _ -> UNSUPPORTED }

    /** The answer to [delete]. */
    public var delete: suspend (String) -> Outcome<Unit> = { UNSUPPORTED }

    /** The answer to [source]. */
    public var source: suspend (String) -> Outcome<PostSource> = { UNSUPPORTED }

    /** The answer to [edit]. */
    public var edit: suspend (String, PostEdit) -> Outcome<Post> = { _, _ -> UNSUPPORTED }

    /** The answer to [upload]. */
    public var upload: suspend (MediaUpload) -> Outcome<MediaAttachment> = { UNSUPPORTED }

    /** The answer to [media]. */
    public var media: suspend (String) -> Outcome<MediaAttachment> = { UNSUPPORTED }

    /** The answer to [describeMedia]. */
    public var describeMedia: suspend (String, String) -> Outcome<MediaAttachment> = { _, _ -> UNSUPPORTED }

    /** The answer to [vote]. */
    public var vote: suspend (String, List<Int>) -> Outcome<Poll> = { _, _ -> UNSUPPORTED }

    override suspend fun publish(draft: PostDraft): Outcome<Post> {
        calls += "publish $draft"
        return publish.invoke(draft)
    }

    override suspend fun schedule(
        draft: PostDraft,
        at: Instant,
    ): Outcome<ScheduledPost> {
        calls += "schedule ${draft.text} at $at"
        return schedule.invoke(draft, at)
    }

    override suspend fun delete(postId: String): Outcome<Unit> {
        calls += "delete $postId"
        return delete.invoke(postId)
    }

    override suspend fun source(postId: String): Outcome<PostSource> {
        calls += "source $postId"
        return source.invoke(postId)
    }

    override suspend fun edit(
        postId: String,
        edit: PostEdit,
    ): Outcome<Post> {
        calls += "edit $postId $edit"
        return this.edit.invoke(postId, edit)
    }

    override suspend fun upload(media: MediaUpload): Outcome<MediaAttachment> {
        calls += "upload ${media.fileName}"
        return upload.invoke(media)
    }

    override suspend fun media(mediaId: String): Outcome<MediaAttachment> {
        calls += "media $mediaId"
        return media.invoke(mediaId)
    }

    override suspend fun describeMedia(
        mediaId: String,
        description: String,
    ): Outcome<MediaAttachment> {
        calls += "describeMedia $mediaId $description"
        return describeMedia.invoke(mediaId, description)
    }

    override suspend fun vote(
        pollId: String,
        choices: List<Int>,
    ): Outcome<Poll> {
        calls += "vote $pollId $choices"
        return vote.invoke(pollId, choices)
    }
}
