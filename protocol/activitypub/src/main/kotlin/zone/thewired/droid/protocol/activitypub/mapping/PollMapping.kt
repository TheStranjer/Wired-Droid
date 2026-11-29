package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.PollOption
import zone.thewired.droid.protocol.activitypub.api.entity.PollEntity
import zone.thewired.droid.protocol.activitypub.api.entity.PollOptionEntity

/** Maps this poll option; the vote count stays null when the server hides it. */
internal fun PollOptionEntity.toPollOption(): PollOption = PollOption(title = title, votesCount = votesCount)

/** Maps this poll to a [Poll]. */
internal fun PollEntity.toPoll(): Poll =
    Poll(
        id = id,
        options = options.map { it.toPollOption() },
        expiresAt = parseInstantOrNull(expiresAt),
        isExpired = isExpired,
        isMultipleChoice = isMultiple,
        votesCount = votesCount,
        votersCount = votersCount,
        ownVotes = ownVotes,
        hasVoted = hasVoted,
    )
