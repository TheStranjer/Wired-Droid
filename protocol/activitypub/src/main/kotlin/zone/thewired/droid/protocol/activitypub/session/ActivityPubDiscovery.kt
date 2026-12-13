package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.ConnectedPreferencesChange
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import zone.thewired.droid.core.protocol.session.DiscoveryApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.entity.ConnectedPreferencesEntity
import zone.thewired.droid.protocol.activitypub.api.entity.ConnectedWeightsEntity
import zone.thewired.droid.protocol.activitypub.api.entity.TagEntity
import zone.thewired.droid.protocol.activitypub.mapping.toConnectedPreferences
import zone.thewired.droid.protocol.activitypub.mapping.toConnectedWeights
import zone.thewired.droid.protocol.activitypub.mapping.toJson

/** The path of the Connected timeline's endpoints. */
private const val CONNECTED_PATH = "/api/v1/wired/timelines/connected"

/** How many trending tags the interest picker asks for. */
private const val TRENDING_TAG_LIMIT = "20"

/** How many followed tags are read; the first page is all the interest picker needs. */
private const val FOLLOWED_TAG_LIMIT = "40"

/** The failure of a Connected call on a server without the Connected timeline. */
private val NO_CONNECTED = Outcome.Failure(SessionError.Unsupported(capability = Capability.ConnectedTimeline))

/** The failure of a trending call on a server without trends. */
private val NO_TRENDS = Outcome.Failure(SessionError.Unsupported(capability = Capability.TrendingPosts))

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

    override suspend fun trendingTags(): Outcome<List<String>> {
        if (!capabilities.has(Capability.TrendingPosts)) return NO_TRENDS
        return api
            .get<List<TagEntity>>(path = "/api/v1/trends/tags", query = mapOf("limit" to TRENDING_TAG_LIMIT))
            .map { response -> response.body.map { it.name } }
    }

    override suspend fun followedTags(): Outcome<List<String>> =
        api
            .get<List<TagEntity>>(path = "/api/v1/followed_tags", query = mapOf("limit" to FOLLOWED_TAG_LIMIT))
            .map { response -> response.body.map { it.name } }

    override suspend fun followTag(name: String): Outcome<Unit> =
        api.post<TagEntity>(path = "/api/v1/tags/${name.encodeURLPathPart()}/follow").map { }
}
