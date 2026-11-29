package zone.thewired.droid.core.data.paging

import zone.thewired.droid.core.protocol.session.SessionError

/** Carries a [SessionError] through Paging's `LoadResult.Error`, which only accepts a throwable. */
public class SessionErrorException(
    /** The session error that ended the load. */
    public val error: SessionError,
) : Exception(error.toString())
