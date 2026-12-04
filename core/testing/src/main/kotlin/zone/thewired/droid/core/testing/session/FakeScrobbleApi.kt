package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.ScrobbleApi
import zone.thewired.droid.core.protocol.session.ScrobbleDraft
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED
import zone.thewired.droid.core.testing.session.FakeDefaults.label

/** A [ScrobbleApi] whose answers a test sets and whose calls it can read back. */
public class FakeScrobbleApi : ScrobbleApi {
    /**
     * Every call so far, e.g. `scrobble Duvet` or `scrobbles 7 null`; a listens call that names a limit ends
     * with it, e.g. `scrobbles 7 null limit 1`.
     */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [scrobble]. */
    public var scrobble: suspend (ScrobbleDraft) -> Outcome<Scrobble> = { UNSUPPORTED }

    /** The answer to [scrobbles]. */
    public var scrobbles: suspend (String, Cursor?) -> Outcome<Page<Scrobble>> = { _, _ -> UNSUPPORTED }

    override suspend fun scrobble(draft: ScrobbleDraft): Outcome<Scrobble> {
        calls += "scrobble ${draft.title}"
        return scrobble.invoke(draft)
    }

    override suspend fun scrobbles(
        accountId: String,
        cursor: Cursor?,
        limit: Int?,
    ): Outcome<Page<Scrobble>> {
        val suffix = if (limit == null) "" else " limit $limit"
        calls += "scrobbles $accountId ${label(cursor)}$suffix"
        return scrobbles.invoke(accountId, cursor)
    }
}
