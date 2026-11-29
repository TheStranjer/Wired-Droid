package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PushApi
import zone.thewired.droid.core.protocol.session.PushNotice
import zone.thewired.droid.core.protocol.session.PushSubscription
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** The path of the account's one push subscription. */
private const val SUBSCRIPTION_PATH = "/api/v1/push/subscription"

/** Push registration and payload reading through the Mastodon client API. */
internal class ActivityPubPush(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
) : PushApi {
    override suspend fun subscribe(subscription: PushSubscription): Outcome<Unit> =
        api
            .postJson<Unit>(path = SUBSCRIPTION_PATH, body = pushSubscriptionBody(subscription))
            .map { }

    override suspend fun unsubscribe(): Outcome<Unit> =
        when (val outcome = api.delete<Unit>(SUBSCRIPTION_PATH)) {
            is Outcome.Success -> {
                Outcome.Success(Unit)
            }

            is Outcome.Failure -> {
                if (outcome.error == SessionError.NotFound) Outcome.Success(Unit) else outcome
            }
        }

    override fun decode(payload: String): PushNotice? = decodePushPayload(payload)
}
