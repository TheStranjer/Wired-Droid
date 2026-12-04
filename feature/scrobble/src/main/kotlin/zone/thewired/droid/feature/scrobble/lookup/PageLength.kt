package zone.thewired.droid.feature.scrobble.lookup

import zone.thewired.droid.core.trackinfo.PageMetadata
import zone.thewired.droid.core.trackinfo.TrackGuess
import zone.thewired.droid.core.trackinfo.statedLengthMillis

/**
 * This guess with the length its page (the guess's [TrackGuess.externalLink]) states, read through [fetch];
 * the guess as it is when the page cannot be fetched or states no length. Never fails.
 */
internal suspend fun TrackGuess.withPageLength(fetch: suspend (String) -> String?): TrackGuess {
    val html = fetch(externalLink) ?: return this
    val length = PageMetadata.parse(html).statedLengthMillis() ?: return this
    return copy(lengthMillis = length)
}
