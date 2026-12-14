package zone.thewired.droid.core.protocol.session

/**
 * Tuning the reader's Connected timeline, and the tags that seed it. Calls a server cannot serve fail with
 * [SessionError.Unsupported].
 */
public interface DiscoveryApi {
    /** Asks for fewer posts like [postId] in the Connected timeline; that post never shows there again. */
    public suspend fun showLess(postId: String): Outcome<Unit>

    /** The reader's current Connected ranking weights. */
    public suspend fun connectedWeights(): Outcome<ConnectedWeights>

    /** Saves [weights] as the reader's Connected ranking weights and gives back what the server kept. */
    public suspend fun saveConnectedWeights(weights: ConnectedWeights): Outcome<ConnectedWeights>

    /** The reader's Connected preferences. */
    public suspend fun connectedPreferences(): Outcome<ConnectedPreferences>

    /** Saves [change] to the reader's Connected preferences and gives back all of them as the server kept them. */
    public suspend fun saveConnectedPreferences(change: ConnectedPreferencesChange): Outcome<ConnectedPreferences>

    /** At most [limit] candidates for ranking on the phone, for a reader whose consent is on-device ranking. */
    public suspend fun connectedCandidates(limit: Int): Outcome<CandidateBatch>

    /** Sends [impressions] to the server and gives how many it accepted. */
    public suspend fun reportImpressions(impressions: List<Impression>): Outcome<Int>

    /** The names of the tags trending on the server, most trending first, without `#`. */
    public suspend fun trendingTags(): Outcome<List<String>>

    /** The names of the tags the reader follows, without `#`. */
    public suspend fun followedTags(): Outcome<List<String>>

    /** Follows the tag [name], given without `#`. */
    public suspend fun followTag(name: String): Outcome<Unit>
}
