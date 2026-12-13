package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.ConnectedReason
import zone.thewired.droid.protocol.activitypub.api.entity.ConnectedReasonEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity

/** The most reasons a post keeps; the server sends no more, and the client never shows more. */
private const val MAX_REASONS = 3

/** The reason kinds that carry nothing besides their kind. */
private val PLAIN_REASONS: Map<String, ConnectedReason> =
    mapOf(
        "followed" to ConnectedReason.Followed,
        "affinity" to ConnectedReason.Affinity,
        "exploration" to ConnectedReason.Exploration,
        "new_author" to ConnectedReason.NewAuthor,
        "similar" to ConnectedReason.Similar,
    )

/** Why the Connected timeline picked this status, in the server's order, without kinds this app does not know. */
internal fun StatusEntity.connectedReasons(): List<ConnectedReason> =
    wired
        ?.connected
        ?.reasons
        .orEmpty()
        .asSequence()
        .mapNotNull { it.toConnectedReason() }
        .take(MAX_REASONS)
        .toList()

/** This reason, or null when its kind is unknown or it lacks what its kind needs. */
internal fun ConnectedReasonEntity.toConnectedReason(): ConnectedReason? =
    when (kind) {
        "social_proof" -> count?.takeIf { it > 0 }?.let { ConnectedReason.SocialProof(count = it) }
        "tag" -> tag?.takeIf { it.isNotBlank() }?.let { ConnectedReason.Tag(name = it) }
        "trending" -> ConnectedReason.Trending(domain = domain?.takeIf { it.isNotBlank() })
        else -> PLAIN_REASONS[kind]
    }
