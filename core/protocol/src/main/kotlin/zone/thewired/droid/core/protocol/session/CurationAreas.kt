package zone.thewired.droid.core.protocol.session

/**
 * The areas of a session through which the reader shapes what they read.
 */
public interface CurationAreas {
    /** The reader's content filters. */
    public val filters: FilterApi

    /** The reader's lists of accounts. */
    public val lists: ListApi

    /** Tuning the Connected timeline and the tags that seed it. */
    public val discovery: DiscoveryApi
}
