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

/** The wire name to ask a server for each [NotificationType]; reactions by their Pleroma-dialect name. */
private val WIRE_NAMES: Map<NotificationType, String> =
    NOTIFICATION_TYPES.entries
        .asSequence()
        .filter { (name, _) -> name != "emoji_reaction" }
        .associate { (name, type) -> type to name }

/** Maps a wire notification type name to a [NotificationType]; unknown names become [NotificationType.Other]. */
internal fun String.toNotificationType(): NotificationType = NOTIFICATION_TYPES[this] ?: NotificationType.Other

/** The wire name of this type, or null for [NotificationType.Other], which no server can be asked for. */
internal fun NotificationType.wireName(): String? = WIRE_NAMES[this]

/** Maps this notification to a [Notification]; the reaction is set only when the server sent an emoji. */
internal fun NotificationEntity.toNotification(localHost: String): Notification =
    Notification(
        id = id,
        type = type.toNotificationType(),
        createdAt = parseInstantOrEpoch(createdAt),
        account = account.toAuthor(localHost),
        post = status?.toPost(localHost),
        reaction = notificationReaction(emoji = emoji, url = emojiUrl, count = 1),
        isSeen = pleroma?.isSeen,
    )

/**
 * The reaction a notification names, or null when the server sent no [emoji]. A custom emoji (one with an
 * image [url]) arrives from Pleroma-dialect servers wrapped in colons, `:blobcat:`; they are stripped so
 * [Reaction.emoji] holds the bare shortcode, as it does for reactions on posts. A Unicode emoji, which has no
 * [url], is kept as sent. [count] is how many reactions the notification stands for.
 */
internal fun notificationReaction(
    emoji: String?,
    url: String?,
    count: Int,
): Reaction? {
    val raw = emoji ?: return null
    val shortcode = if (url == null) raw else raw.removeSurrounding(delimiter = ":")
    return Reaction(emoji = shortcode, url = url, count = count, isMine = false)
}
