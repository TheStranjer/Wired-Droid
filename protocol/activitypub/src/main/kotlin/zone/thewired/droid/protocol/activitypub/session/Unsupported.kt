package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/** The answer of an area that is not built yet: the server cannot do this. */
internal val UNSUPPORTED: Outcome.Failure = Outcome.Failure(SessionError.Unsupported(capability = null))
