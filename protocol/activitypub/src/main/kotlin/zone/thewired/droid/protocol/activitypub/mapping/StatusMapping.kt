package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Boost
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.protocol.activitypub.api.entity.EmojiReactionEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity

/** Maps a wire visibility name, ignoring case, to a [Visibility]; unknown names become [Visibility.Public]. */
internal fun String.toVisibility(): Visibility =
    when (lowercase()) {
        "unlisted" -> Visibility.Unlisted
        "private" -> Visibility.FollowersOnly
        "direct" -> Visibility.Direct
        "local" -> Visibility.LocalOnly
        else -> Visibility.Public
    }

/** The name the Mastodon client API gives this visibility. */
internal fun Visibility.toWire(): String =
    when (this) {
        Visibility.Public -> "public"
        Visibility.Unlisted -> "unlisted"
        Visibility.FollowersOnly -> "private"
        Visibility.Direct -> "direct"
        Visibility.LocalOnly -> "local"
    }

/** Maps this emoji reaction to a [Reaction]. */
internal fun EmojiReactionEntity.toReaction(): Reaction =
    Reaction(emoji = name, url = url, count = count, isMine = isMine)

/** Maps this status to a [Post]; a boost maps its inner status and records the wrapper as the [Boost]. */
internal fun StatusEntity.toPost(localHost: String): Post {
    val inner = reblog ?: return toUnboostedPost(localHost)
    val boost =
        Boost(
            id = id,
            by = account.toAuthor(localHost),
            createdAt = parseInstantOrEpoch(createdAt),
        )
    val post = inner.toUnboostedPost(localHost)
    return post.copy(
        boost = boost,
        filters = (filtered + inner.filtered).toPostFilters(),
        connectedReasons = connectedReasons().ifEmpty { post.connectedReasons },
    )
}

/** Maps this status field for field, ignoring any boost wrapper. */
private fun StatusEntity.toUnboostedPost(localHost: String): Post =
    Post(
        id = id,
        url = url,
        author = account.toAuthor(localHost),
        createdAt = parseInstantOrEpoch(createdAt),
        editedAt = parseInstantOrNull(editedAt),
        content = content,
        spoilerText = spoilerText,
        isSensitive = isSensitive,
        visibility = visibility.toVisibility(),
        media = mediaAttachments.map { it.toMedia() },
        poll = poll?.toPoll(),
        mentions = mentions.map { it.toHandle(localHost) },
        tags = tags.map { it.name },
        emojis = emojis.map { it.toCustomEmoji() },
        replyToId = inReplyToId,
        replyTo = replyTarget(localHost),
        repliesCount = repliesCount,
        boostsCount = reblogsCount,
        favouritesCount = favouritesCount,
        quotesCount = quotesCount ?: pleroma?.quotesCount,
        isFavourited = isFavourited,
        isBoosted = isReblogged,
        isBookmarked = isBookmarked,
        reactions = pleroma?.emojiReactions.orEmpty().map { it.toReaction() },
        boost = null,
        quote = toQuote(localHost),
        filters = filtered.toPostFilters(),
        isPinned = isPinned,
        card = card?.toLinkCard(),
        connectedReasons = connectedReasons(),
    )

/**
 * The handle of the account this status replies to: the author's own on a self-reply, else the mentioned
 * account with that id, else the dialect's `in_reply_to_account_acct`; null when it is not a reply or none
 * of them names the account.
 */
private fun StatusEntity.replyTarget(localHost: String): Handle? =
    when (val targetId = inReplyToAccountId) {
        null -> {
            null
        }

        account.id -> {
            account.toHandle(localHost)
        }

        else -> {
            mentions.firstOrNull { it.id == targetId }?.toHandle(localHost)
                ?: pleroma?.inReplyToAccountAcct?.let { acct ->
                    handleFromAcct(acct = acct, username = acct.substringBefore('@'), localHost = localHost)
                }
        }
    }
