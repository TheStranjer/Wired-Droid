package zone.thewired.droid.core.data.ranking

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.ranking.PersonalModel

/** The stand-ins the ranking tests share. */
internal object RankingDoubles {
    /** Models and sharing choices held in memory. */
    class MemoryModels : PersonalModelStore {
        /** The model kept for each account. */
        val saved: MutableMap<AccountKey, PersonalModel> = mutableMapOf()

        /** The accounts that share their model. */
        val shared: MutableSet<AccountKey> = mutableSetOf()

        override suspend fun model(account: AccountKey): PersonalModel? = saved[account]

        override suspend fun save(
            account: AccountKey,
            model: PersonalModel,
        ) {
            saved[account] = model
        }

        override suspend fun isShared(account: AccountKey): Boolean = account in shared

        override suspend fun setShared(
            account: AccountKey,
            isShared: Boolean,
        ) {
            if (isShared) shared.add(account) else shared.remove(account)
        }
    }
}
