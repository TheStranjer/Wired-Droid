package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Scrobble

/** Posting and listing listens; only where the server has [zone.thewired.droid.core.protocol.Capability.Scrobbles]. */
public interface ScrobbleApi {
    /** Posts [draft] as a listen of the signed-in account, dated now, and answers the listen the server kept. */
    public suspend fun scrobble(draft: ScrobbleDraft): Outcome<Scrobble>

    /**
     * One page of the listens of the account [accountId], newest first, starting at [cursor] (null: the newest),
     * of at most [limit] listens (null: the protocol's usual page size).
     */
    public suspend fun scrobbles(
        accountId: String,
        cursor: Cursor?,
        limit: Int? = null,
    ): Outcome<Page<Scrobble>>
}
