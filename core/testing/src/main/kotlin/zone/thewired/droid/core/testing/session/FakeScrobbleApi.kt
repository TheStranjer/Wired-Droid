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
    /** Every call so far, e.g. `scrobble Duvet`. */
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
    ): Outcome<Page<Scrobble>> {
        calls += "scrobbles $accountId ${label(cursor)}"
        return scrobbles.invoke(accountId, cursor)
    }
}
