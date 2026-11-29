package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostDraft
import zone.thewired.droid.core.protocol.session.PublishingApi
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** Writing posts, uploading media and voting through the Mastodon client API; not built yet. */
internal class ActivityPubPublishing(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
) : PublishingApi {
    override suspend fun publish(draft: PostDraft): Outcome<Post> = UNSUPPORTED

    override suspend fun delete(postId: String): Outcome<Unit> = UNSUPPORTED

    override suspend fun upload(media: MediaUpload): Outcome<MediaAttachment> = UNSUPPORTED

    override suspend fun vote(
        pollId: String,
        choices: List<Int>,
    ): Outcome<Poll> = UNSUPPORTED
}
