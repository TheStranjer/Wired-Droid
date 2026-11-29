package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/** What the fakes answer until a test replaces a lambda. */
internal object FakeDefaults {
    /** The failure every fake call returns by default: the server cannot do this. */
    val UNSUPPORTED: Outcome.Failure = Outcome.Failure(SessionError.Unsupported(capability = null))

    private const val NO_CURSOR = "null"

    /** The text recorded in a call log for [cursor]: its value, or `null` when there is none. */
    fun label(cursor: Cursor?): String = cursor?.value ?: NO_CURSOR
}
