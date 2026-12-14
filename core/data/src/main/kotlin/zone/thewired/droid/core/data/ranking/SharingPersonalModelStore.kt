package zone.thewired.droid.core.data.ranking

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.ranking.PersonalModel

/** The [local] store, taking the server's newer model before a read and publishing after a save, by [sharing]. */
internal class SharingPersonalModelStore(
    /** The models kept on the phone. */
    private val local: PersonalModelStore,
    /** Carries shared models to and from the server. */
    private val sharing: ModelSharing,
) : PersonalModelStore by local {
    override suspend fun model(account: AccountKey): PersonalModel? {
        sharing.adopt(account)
        return local.model(account)
    }

    override suspend fun save(
        account: AccountKey,
        model: PersonalModel,
    ) {
        local.save(account = account, model = model)
        sharing.publish(account = account, model = model)
    }
}
