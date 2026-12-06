package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.protocol.activitypub.api.entity.RelationshipEntity

/** Maps this relationship to a [Relationship]. */
internal fun RelationshipEntity.toRelationship(): Relationship =
    Relationship(
        accountId = id,
        isFollowing = isFollowing,
        isFollowedBy = isFollowedBy,
        isRequested = isRequested,
        isBlocking = isBlocking,
        isMuting = isMuting,
        isBlockedBy = isBlockedBy,
        isRequestedBy = isRequestedBy,
    )
