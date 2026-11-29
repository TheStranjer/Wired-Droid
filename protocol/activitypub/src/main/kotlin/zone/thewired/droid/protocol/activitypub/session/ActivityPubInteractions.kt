package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.InteractionApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** Favouriting, boosting, bookmarking and reacting through the Mastodon client API; not built yet. */
internal class ActivityPubInteractions(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
) : InteractionApi {
    override suspend fun setFavourite(
        postId: String,
        favourite: Boolean,
    ): Outcome<Post> = UNSUPPORTED

    override suspend fun setBoost(
        postId: String,
        boost: Boolean,
    ): Outcome<Post> = UNSUPPORTED

    override suspend fun setBookmark(
        postId: String,
        bookmark: Boolean,
    ): Outcome<Post> = UNSUPPORTED

    override suspend fun setReaction(
        postId: String,
        emoji: String,
        react: Boolean,
    ): Outcome<Post> = UNSUPPORTED
}
