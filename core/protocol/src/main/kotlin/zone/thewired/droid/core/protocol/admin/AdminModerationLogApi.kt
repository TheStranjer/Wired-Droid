package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/** The server's log of what staff did, for staff. */
public interface AdminModerationLogApi {
    /**
     * One page of log entries from [cursor] (null for the first), newest first; only those matching [search]
     * when not null.
     */
    public suspend fun entries(
        search: String?,
        cursor: Cursor?,
    ): Outcome<Page<AdminLogEntry>>
}
