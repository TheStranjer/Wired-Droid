package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.CandidateBatch
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.ConnectedPreferencesChange
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import zone.thewired.droid.core.protocol.session.DiscoveryApi
import zone.thewired.droid.core.protocol.session.Impression
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.entity.CandidateBatchEntity
import zone.thewired.droid.protocol.activitypub.api.entity.ConnectedPreferencesEntity
import zone.thewired.droid.protocol.activitypub.api.entity.ConnectedWeightsEntity
import zone.thewired.droid.protocol.activitypub.api.entity.ImpressionsAcceptedEntity
import zone.thewired.droid.protocol.activitypub.api.entity.TagEntity
import zone.thewired.droid.protocol.activitypub.mapping.toCandidateBatch
import zone.thewired.droid.protocol.activitypub.mapping.toConnectedPreferences
import zone.thewired.droid.protocol.activitypub.mapping.toConnectedWeights
import zone.thewired.droid.protocol.activitypub.mapping.toImpressionsJson
import zone.thewired.droid.protocol.activitypub.mapping.toJson

/** The path of the Connected timeline's endpoints. */
private const val CONNECTED_PATH = "/api/v1/wired/timelines/connected"

/** The query parameter that bounds how many items an answer holds. */
private const val LIMIT_PARAMETER = "limit"

/** How many trending tags the interest picker asks for. */
private const val TRENDING_TAG_LIMIT = "20"

/** How many followed tags are read; the first page is all the interest picker needs. */
private const val FOLLOWED_TAG_LIMIT = "40"

/** The failure of a Connected call on a server without the Connected timeline. */
private val NO_CONNECTED = Outcome.Failure(SessionError.Unsupported(capability = Capability.ConnectedTimeline))

/** The failure of a trending call on a server without trends. */
private val NO_TRENDS = Outcome.Failure(SessionError.Unsupported(capability = Capability.TrendingPosts))

/** The most impressions the server takes in one request. */
private const val MAX_IMPRESSIONS_PER_REQUEST = 200

/** The most candidates the server gives in one batch. */
private const val MAX_CANDIDATES = 1000

/**
 * Posts [impressions] through [api] in requests the server will take and adds up what it accepted,
 * stopping at the first request that fails.
 */
private suspend fun postImpressions(
    api: ApiClient,
    impressions: List<Impression>,
): Outcome<Int> {
    var accepted = 0
    for (chunk in impressions.chunked(MAX_IMPRESSIONS_PER_REQUEST)) {
        val path = "$CONNECTED_PATH/impressions"
        when (val answer = api.postJson<ImpressionsAcceptedEntity>(path = path, body = chunk.toImpressionsJson())) {
            is Outcome.Success -> accepted += answer.value.body.accepted
            is Outcome.Failure -> return answer
        }
    }
    return Outcome.Success(accepted)
}

/** Tuning the Connected timeline and the tags that seed it, through the Mastodon client API. */
internal class ActivityPubDiscovery(
    /** The client every call goes through. */
    private val api: ApiClient,
    /** What the account's server can do. */
    private val capabilities: Capabilities,
) : DiscoveryApi {
    override suspend fun showLess(postId: String): Outcome<Unit> {
        if (!capabilities.has(Capability.ConnectedTimeline)) return NO_CONNECTED
        val body = buildJsonObject { put(key = "status_id", value = postId) }
        return api.postJson<Unit>(path = "$CONNECTED_PATH/show_less", body = body).map { }
    }

    override suspend fun connectedWeights(): Outcome<ConnectedWeights> {
        if (!capabilities.has(Capability.ConnectedTimeline)) return NO_CONNECTED
        return api.get<ConnectedWeightsEntity>(path = "$CONNECTED_PATH/weights").map { it.body.toConnectedWeights() }
    }

    override suspend fun saveConnectedWeights(weights: ConnectedWeights): Outcome<ConnectedWeights> {
        if (!capabilities.has(Capability.ConnectedTimeline)) return NO_CONNECTED
        return api
            .putJson<ConnectedWeightsEntity>(path = "$CONNECTED_PATH/weights", body = weights.toJson())
            .map { it.body.toConnectedWeights() }
    }

    override suspend fun connectedPreferences(): Outcome<ConnectedPreferences> {
        if (!capabilities.has(Capability.ConnectedTimeline)) return NO_CONNECTED
        return api
            .get<ConnectedPreferencesEntity>(path = "$CONNECTED_PATH/preferences")
            .map { it.body.toConnectedPreferences() }
    }

    override suspend fun saveConnectedPreferences(change: ConnectedPreferencesChange): Outcome<ConnectedPreferences> {
        if (!capabilities.has(Capability.ConnectedTimeline)) return NO_CONNECTED
        return api
            .putJson<ConnectedPreferencesEntity>(path = "$CONNECTED_PATH/preferences", body = change.toJson())
            .map { it.body.toConnectedPreferences() }
    }

    override suspend fun connectedCandidates(limit: Int): Outcome<CandidateBatch> {
        if (!capabilities.has(Capability.ConnectedTimeline)) return NO_CONNECTED
        val kept = limit.coerceIn(minimumValue = 1, maximumValue = MAX_CANDIDATES)
        val query = mapOf(LIMIT_PARAMETER to kept.toString())
        return api
            .get<CandidateBatchEntity>(path = "$CONNECTED_PATH/candidates", query = query)
            .map { it.body.toCandidateBatch() }
    }

    override suspend fun reportImpressions(impressions: List<Impression>): Outcome<Int> {
        if (!capabilities.has(Capability.ConnectedTimeline)) return NO_CONNECTED
        return postImpressions(api = api, impressions = impressions)
    }

    override suspend fun trendingTags(): Outcome<List<String>> {
        if (!capabilities.has(Capability.TrendingPosts)) return NO_TRENDS
        return api
            .get<List<TagEntity>>(path = "/api/v1/trends/tags", query = mapOf(LIMIT_PARAMETER to TRENDING_TAG_LIMIT))
            .map { response -> response.body.map { it.name } }
    }

    override suspend fun followedTags(): Outcome<List<String>> =
        api
            .get<List<TagEntity>>(path = "/api/v1/followed_tags", query = mapOf(LIMIT_PARAMETER to FOLLOWED_TAG_LIMIT))
            .map { response -> response.body.map { it.name } }

    override suspend fun followTag(name: String): Outcome<Unit> =
        api.post<TagEntity>(path = "/api/v1/tags/${name.encodeURLPathPart()}/follow").map { }
}
