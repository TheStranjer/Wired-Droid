package zone.thewired.droid.core.trackinfo

import io.ktor.http.Url
import io.ktor.http.parseUrl
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink

/**
 * The start of an http or https link with a host. Checked on the text itself, because the URL parser fills in a
 * scheme and a host for text that has none.
 */
private val WEB_LINK = Regex("""^https?://[^/?#]""", RegexOption.IGNORE_CASE)

/**
 * Every [TrackLookup] the app has, in [TrackLookup.priority] order. [lookup] tries those that handle a link
 * until one finds it; each step is noted in [log].
 */
public class TrackLookupChain(
    lookups: Set<TrackLookup>,
    /** Where the steps are noted. */
    private val log: LogSink,
) {
    /** The lookups, first tried first. */
    private val ordered: List<TrackLookup> = lookups.sortedWith(compareBy({ it.priority }, { it.name }))

    /**
     * What the link [address] plays: the first [LookupResult.Found] of the lookups that handle it, else the
     * last failure, else [LookupResult.NotHandled] (also for text that is not an http or https link).
     */
    public suspend fun lookup(address: String): LookupResult {
        val url = parseWebLink(address.trim()) ?: return LookupResult.NotHandled
        var outcome: LookupResult = LookupResult.NotHandled
        for (lookup in ordered.asSequence().filter { it.handles(url) }) {
            val result = lookup.lookup(url)
            note("${lookup.name}: ${result::class.simpleName.orEmpty()}")
            if (result !is LookupResult.NotHandled) outcome = result
            if (result is LookupResult.Found) break
        }
        return outcome
    }

    /** [text] as a URL, or null when it is not a readable http or https link. */
    private fun parseWebLink(text: String): Url? = if (WEB_LINK.containsMatchIn(text)) parseUrl(text) else null

    /** Writes one step of the chain to the log. */
    private fun note(message: String) {
        log.log(level = LogLevel.Debug, tag = "TrackLookupChain", message = message)
    }
}
