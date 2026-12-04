package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.protocol.session.NotificationGroup
import zone.thewired.droid.protocol.activitypub.api.entity.GroupedNotificationsEntity
import zone.thewired.droid.protocol.activitypub.api.entity.NotificationGroupEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity

/** Maps this envelope's groups to [NotificationGroup]s, looking their accounts and posts up in the envelope. */
internal fun GroupedNotificationsEntity.toGroups(localHost: String): List<NotificationGroup> {
    val authors = accounts.associate { it.id to it.toAuthor(localHost) }
    val posts = statuses.associateBy { it.id }
    return notificationGroups.map { it.toGroup(authors = authors, posts = posts, localHost = localHost) }
}

/** Maps one group; accounts or a post missing from the envelope are left out. */
private fun NotificationGroupEntity.toGroup(
    authors: Map<String, Author>,
    posts: Map<String, StatusEntity>,
    localHost: String,
): NotificationGroup =
    NotificationGroup(
        key = groupKey,
        type = type.toNotificationType(),
        count = notificationsCount,
        newestId = mostRecentNotificationId,
        latestAt = parseInstantOrEpoch(latestPageNotificationAt),
        accounts = sampleAccountIds.mapNotNull(authors::get),
        post = statusId?.let(posts::get)?.toPost(localHost),
        reaction = emoji?.let { Reaction(emoji = it, url = emojiUrl, count = notificationsCount, isMine = false) },
    )
