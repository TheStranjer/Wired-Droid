package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.admin.AdminLogEntry
import zone.thewired.droid.core.protocol.admin.AdminModerationLogApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** An [AdminModerationLogApi] whose answers a test sets and whose calls it can read back. */
public class FakeAdminModerationLogApi : AdminModerationLogApi {
    /** Every call so far, e.g. `entries spammer null`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [entries]. */
    public var entries: suspend (String?, Cursor?) -> Outcome<Page<AdminLogEntry>> = { _, _ -> UNSUPPORTED }

    override suspend fun entries(
        search: String?,
        cursor: Cursor?,
    ): Outcome<Page<AdminLogEntry>> {
        calls += "entries ${search ?: "null"} ${cursor?.value ?: "null"}"
        return entries.invoke(search, cursor)
    }
}
