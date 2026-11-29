package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.ProfileApi
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** Profiles and following through the Mastodon client API; not built yet. */
internal class ActivityPubProfiles(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
) : ProfileApi {
    override suspend fun profile(accountId: String): Outcome<Profile> = UNSUPPORTED

    override suspend fun posts(
        accountId: String,
        cursor: Cursor?,
    ): Outcome<Page<Post>> = UNSUPPORTED

    override suspend fun relationship(accountId: String): Outcome<Relationship> = UNSUPPORTED

    override suspend fun setFollowing(
        accountId: String,
        follow: Boolean,
    ): Outcome<Relationship> = UNSUPPORTED
}
