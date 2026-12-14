package zone.thewired.droid.core.data.ranking

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.ranking.PersonalModel

/** Keeps each account's personal ranking model on the phone. */
public interface PersonalModelStore {
    /** The model kept for [account], or null when there is none that can be read. */
    public suspend fun model(account: AccountKey): PersonalModel?

    /** Keeps [model] for [account], in place of any earlier one. */
    public suspend fun save(
        account: AccountKey,
        model: PersonalModel,
    )
}
