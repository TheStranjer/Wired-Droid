package zone.thewired.droid.core.trackinfo

import io.ktor.http.Url

/** One way of finding out what a link plays, usually one service. */
public interface TrackLookup {
    /** A short lowercase name for logs, e.g. `bandcamp`. */
    public val name: String

    /** The order among lookups that handle the same link: lower goes first. Fallbacks use high numbers. */
    public val priority: Int

    /** Whether this lookup knows links like [url]. It must not do any I/O. */
    public fun handles(url: Url): Boolean

    /** What [url] plays; called only when [handles] said yes. Never throws. */
    public suspend fun lookup(url: Url): LookupResult
}
