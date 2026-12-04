package zone.thewired.droid.core.datastore

import kotlinx.coroutines.flow.Flow

/** Keeps the drafts of each account on the device; the account is its `storageKey`. */
public interface DraftStore {
    /** The drafts of [account], newest first, as they change. */
    public fun drafts(account: String): Flow<List<StoredDraft>>

    /** The draft of [account] for [context], or null when there is none. */
    public suspend fun draft(
        account: String,
        context: String,
    ): StoredDraft?

    /** Keeps [draft] for [account], replacing the draft of the same context. */
    public suspend fun save(
        account: String,
        draft: StoredDraft,
    )

    /** Deletes the draft of [account] for [context], if there is one. */
    public suspend fun delete(
        account: String,
        context: String,
    )
}
