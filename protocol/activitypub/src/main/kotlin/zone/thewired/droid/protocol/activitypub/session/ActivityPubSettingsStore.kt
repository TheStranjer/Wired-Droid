package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SettingsStoreApi
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** Settings documents kept on the server, through the Mastodon client API; not built yet. */
internal class ActivityPubSettingsStore(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
) : SettingsStoreApi {
    override suspend fun read(app: String): Outcome<String?> = UNSUPPORTED

    override suspend fun write(
        app: String,
        json: String,
    ): Outcome<Unit> = UNSUPPORTED
}
