package zone.thewired.droid.protocol.activitypub.mapping

import kotlin.time.Instant

/** The stand-in for a required time the server sent blank or unparseable: the Unix epoch. */
internal val EPOCH: Instant = Instant.fromEpochSeconds(0)

/** Parses an ISO 8601 [text] to an [Instant], or returns null when it is null, blank or unparseable. */
internal fun parseInstantOrNull(text: String?): Instant? {
    if (text.isNullOrBlank()) return null
    return try {
        Instant.parse(text)
    } catch (ignored: IllegalArgumentException) {
        null
    }
}

/** Parses a required ISO 8601 [text] to an [Instant], falling back to [EPOCH] when it is blank or unparseable. */
internal fun parseInstantOrEpoch(text: String?): Instant = parseInstantOrNull(text) ?: EPOCH
