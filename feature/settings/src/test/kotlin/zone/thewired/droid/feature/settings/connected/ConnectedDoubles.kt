package zone.thewired.droid.feature.settings.connected

import zone.thewired.droid.core.data.ranking.PersonalModelStore
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.ranking.PersonalModel

/** The stand-ins the Connected settings tests share. */
internal object ConnectedDoubles {
    /** No models, and sharing choices held in memory. */
    class MemoryModels : PersonalModelStore {
        /** The accounts that share their model. */
        val shared: MutableSet<AccountKey> = mutableSetOf()

        override suspend fun model(account: AccountKey): PersonalModel? = null

        override suspend fun save(
            account: AccountKey,
            model: PersonalModel,
        ) = Unit

        override suspend fun isShared(account: AccountKey): Boolean = account in shared

        override suspend fun setShared(
            account: AccountKey,
            isShared: Boolean,
        ) {
            if (isShared) shared.add(account) else shared.remove(account)
        }
    }
}
