package zone.thewired.droid.protocol.activitypub.api

import zone.thewired.droid.core.protocol.session.Cursor

/** A successful answer: the decoded [body] and where the neighbouring pages are. */
internal data class Response<T>(
    /** The decoded answer. */
    val body: T,
    /** Where the older page starts, or null when this is the last one. */
    val next: Cursor?,
    /** Where the newer page starts, or null when this is the first one. */
    val previous: Cursor?,
)
