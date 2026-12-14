package zone.thewired.droid.core.data.ranking

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.ranking.PersonalModel

/** Keeps each account's personal ranking model on the phone. */
public interface PersonalModelStore {
    /**
     * The model kept for [account], or null when there is none that can be read. For an account that shares its
     * model, the app's own store first asks the server for a newer one, so this may wait on the network.
     */
    public suspend fun model(account: AccountKey): PersonalModel?

    /** Keeps [model] for [account], in place of any earlier one; the app's own store also publishes a shared one. */
    public suspend fun save(
        account: AccountKey,
        model: PersonalModel,
    )

    /** Whether the reader of [account] chose to carry the model to their other devices; false until they do. */
    public suspend fun isShared(account: AccountKey): Boolean

    /**
     * Keeps whether [account] shares its model, and nothing else: [ModelSharing.setShared] also publishes or
     * deletes the server's copy.
     */
    public suspend fun setShared(
        account: AccountKey,
        isShared: Boolean,
    )
}
