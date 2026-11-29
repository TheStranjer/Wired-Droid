package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.ConversationSummary
import zone.thewired.droid.protocol.activitypub.api.entity.ConversationEntity

/** Maps this conversation to a [ConversationSummary]. */
internal fun ConversationEntity.toConversation(localHost: String): ConversationSummary =
    ConversationSummary(
        id = id,
        participants = accounts.map { it.toAuthor(localHost) },
        lastPost = lastStatus?.toPost(localHost),
        isUnread = isUnread,
    )
