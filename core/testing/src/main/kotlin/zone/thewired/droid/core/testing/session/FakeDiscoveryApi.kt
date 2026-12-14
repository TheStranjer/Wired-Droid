package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.session.CandidateBatch
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.ConnectedPreferencesChange
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import zone.thewired.droid.core.protocol.session.DiscoveryApi
import zone.thewired.droid.core.protocol.session.Impression
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** A [DiscoveryApi] whose answers a test sets and whose calls it can read back. */
public class FakeDiscoveryApi : DiscoveryApi {
    /** Every call so far, e.g. `followTag lain`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [showLess]. */
    public var showLess: suspend (String) -> Outcome<Unit> = { UNSUPPORTED }

    /** The answer to [connectedWeights]. */
    public var connectedWeights: suspend () -> Outcome<ConnectedWeights> = { UNSUPPORTED }

    /** The answer to [saveConnectedWeights]. */
    public var saveConnectedWeights: suspend (ConnectedWeights) -> Outcome<ConnectedWeights> = { UNSUPPORTED }

    /** The answer to [connectedPreferences]. */
    public var connectedPreferences: suspend () -> Outcome<ConnectedPreferences> = { UNSUPPORTED }

    /** The answer to [saveConnectedPreferences]. */
    public var saveConnectedPreferences: suspend (ConnectedPreferencesChange) -> Outcome<ConnectedPreferences> =
        { UNSUPPORTED }

    /** The answer to [connectedCandidates]. */
    public var connectedCandidates: suspend (Int) -> Outcome<CandidateBatch> = { UNSUPPORTED }

    /** The answer to [reportImpressions]. */
    public var reportImpressions: suspend (List<Impression>) -> Outcome<Int> = { UNSUPPORTED }

    /** The answer to [trendingTags]. */
    public var trendingTags: suspend () -> Outcome<List<String>> = { UNSUPPORTED }

    /** The answer to [followedTags]. */
    public var followedTags: suspend () -> Outcome<List<String>> = { UNSUPPORTED }

    /** The answer to [followTag]. */
    public var followTag: suspend (String) -> Outcome<Unit> = { UNSUPPORTED }

    override suspend fun showLess(postId: String): Outcome<Unit> {
        calls += "showLess $postId"
        return showLess.invoke(postId)
    }

    override suspend fun connectedWeights(): Outcome<ConnectedWeights> {
        calls += "connectedWeights"
        return connectedWeights.invoke()
    }

    override suspend fun saveConnectedWeights(weights: ConnectedWeights): Outcome<ConnectedWeights> {
        calls += "saveConnectedWeights"
        return saveConnectedWeights.invoke(weights)
    }

    override suspend fun connectedPreferences(): Outcome<ConnectedPreferences> {
        calls += "connectedPreferences"
        return connectedPreferences.invoke()
    }

    override suspend fun saveConnectedPreferences(change: ConnectedPreferencesChange): Outcome<ConnectedPreferences> {
        calls += "saveConnectedPreferences"
        return saveConnectedPreferences.invoke(change)
    }

    override suspend fun connectedCandidates(limit: Int): Outcome<CandidateBatch> {
        calls += "connectedCandidates $limit"
        return connectedCandidates.invoke(limit)
    }

    override suspend fun reportImpressions(impressions: List<Impression>): Outcome<Int> {
        calls += "reportImpressions ${impressions.size}"
        return reportImpressions.invoke(impressions)
    }

    override suspend fun trendingTags(): Outcome<List<String>> {
        calls += "trendingTags"
        return trendingTags.invoke()
    }

    override suspend fun followedTags(): Outcome<List<String>> {
        calls += "followedTags"
        return followedTags.invoke()
    }

    override suspend fun followTag(name: String): Outcome<Unit> {
        calls += "followTag $name"
        return followTag.invoke(name)
    }
}
