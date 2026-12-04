package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.protocol.activitypub.api.entity.NotificationEntity

/** The wire notification type names this client knows, each with the [NotificationType] it maps to. */
private val NOTIFICATION_TYPES: Map<String, NotificationType> =
    mapOf(
        "mention" to NotificationType.Mention,
        "reblog" to NotificationType.Boost,
        "favourite" to NotificationType.Favourite,
        "follow" to NotificationType.Follow,
        "follow_request" to NotificationType.FollowRequest,
        "poll" to NotificationType.PollEnded,
        "update" to NotificationType.PostEdited,
        "status" to NotificationType.NewPost,
        "pleroma:emoji_reaction" to NotificationType.Reaction,
        "emoji_reaction" to NotificationType.Reaction,
        "quote" to NotificationType.Quote,
        "pleroma:chat_mention" to NotificationType.ChatMention,
    )

/** Maps a wire notification type name to a [NotificationType]; unknown names become [NotificationType.Other]. */
internal fun String.toNotificationType(): NotificationType = NOTIFICATION_TYPES[this] ?: NotificationType.Other

/** Maps this notification to a [Notification]; the reaction is set only when the server sent an emoji. */
internal fun NotificationEntity.toNotification(localHost: String): Notification =
    Notification(
        id = id,
        type = type.toNotificationType(),
        createdAt = parseInstantOrEpoch(createdAt),
        account = account.toAuthor(localHost),
        post = status?.toPost(localHost),
        reaction = emoji?.let { Reaction(emoji = it, url = emojiUrl, count = 1, isMine = false) },
        isSeen = pleroma?.isSeen,
    )
