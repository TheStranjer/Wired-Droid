package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PushApi
import zone.thewired.droid.core.protocol.session.PushSubscription
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** Push registration through the Mastodon client API; not built yet. */
internal class ActivityPubPush(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
) : PushApi {
    override suspend fun subscribe(subscription: PushSubscription): Outcome<Unit> = UNSUPPORTED

    override suspend fun unsubscribe(): Outcome<Unit> = UNSUPPORTED
}
