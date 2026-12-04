package zone.thewired.droid.feature.notifications

import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has

/** The kinds of notifications the list can be limited to; each stands for the [types] it shows. */
public enum class NotificationFilter(
    /** The notification types shown; empty means every type. */
    public val types: Set<NotificationType>,
) {
    /** Every notification. */
    All(emptySet()),

    /** Mentions only. */
    Mentions(setOf(NotificationType.Mention)),

    /** Boosts only. */
    Boosts(setOf(NotificationType.Boost)),

    /** Favourites only. */
    Favourites(setOf(NotificationType.Favourite)),

    /** Follows and follow requests. */
    Follows(setOf(NotificationType.Follow, NotificationType.FollowRequest)),

    /** Ended polls only. */
    Polls(setOf(NotificationType.PollEnded)),

    /** Emoji reactions only. */
    Reactions(setOf(NotificationType.Reaction)),
}

/** The filters a server with [capabilities] can offer: reactions only where it has them. */
internal fun availableFilters(capabilities: Capabilities): List<NotificationFilter> =
    NotificationFilter.entries.filter {
        it != NotificationFilter.Reactions || capabilities.has(Capability.EmojiReactions)
    }
