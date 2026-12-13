package zone.thewired.droid.protocol.activitypub.mapping

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import zone.thewired.droid.protocol.activitypub.api.entity.ConnectedWeightsEntity

/** These weights in the app's terms. */
internal fun ConnectedWeightsEntity.toConnectedWeights(): ConnectedWeights =
    ConnectedWeights(
        affinity = affinity,
        socialProof = socialProof,
        velocity = velocity,
        tagAffinity = tagAffinity,
        replies = replies,
        exploration = exploration,
        outOfNetwork = outOfNetwork,
        content = content,
        visual = visual,
    )

/** The JSON body that saves these weights: every key, so the server keeps exactly what the reader sees. */
internal fun ConnectedWeights.toJson(): JsonObject =
    buildJsonObject {
        put(key = "affinity", value = affinity)
        put(key = "social_proof", value = socialProof)
        put(key = "velocity", value = velocity)
        put(key = "tag_affinity", value = tagAffinity)
        put(key = "replies", value = replies)
        put(key = "exploration", value = exploration)
        put(key = "out_of_network", value = outOfNetwork)
        put(key = "content", value = content)
        put(key = "visual", value = visual)
    }
