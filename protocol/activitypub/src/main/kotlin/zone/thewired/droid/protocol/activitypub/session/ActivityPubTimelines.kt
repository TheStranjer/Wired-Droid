package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.TimelineApi
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** Timelines and threads through the Mastodon client API; not built yet. */
internal class ActivityPubTimelines(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
) : TimelineApi {
    override suspend fun timeline(
        kind: TimelineKind,
        cursor: Cursor?,
    ): Outcome<Page<Post>> = UNSUPPORTED

    override suspend fun thread(postId: String): Outcome<PostThread> = UNSUPPORTED
}
