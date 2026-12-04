package zone.thewired.droid.core.database.codec

import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.PollOption
import zone.thewired.droid.core.model.Reaction
import kotlin.time.Instant

/** This attachment in its cached form. */
internal fun MediaAttachment.toCached(): CachedMedia =
    CachedMedia(
        id = id,
        type = type.name,
        url = url,
        previewUrl = previewUrl,
        description = description,
        blurhash = blurhash,
        width = width,
        height = height,
    )

/** The attachment this holds. */
internal fun CachedMedia.toMedia(): MediaAttachment =
    MediaAttachment(
        id = id,
        type = MediaType.valueOf(type),
        url = url,
        previewUrl = previewUrl,
        description = description,
        blurhash = blurhash,
        width = width,
        height = height,
    )

/** This poll in its cached form. */
internal fun Poll.toCached(): CachedPoll =
    CachedPoll(
        id = id,
        options = options.map { it.toCached() },
        expiresAt = expiresAt?.toString(),
        isExpired = isExpired,
        isMultipleChoice = isMultipleChoice,
        votesCount = votesCount,
        votersCount = votersCount,
        ownVotes = ownVotes,
        hasVoted = hasVoted,
    )

/** The poll this holds. */
internal fun CachedPoll.toPoll(): Poll =
    Poll(
        id = id,
        options = options.map { it.toOption() },
        expiresAt = expiresAt?.let { Instant.parse(it) },
        isExpired = isExpired,
        isMultipleChoice = isMultipleChoice,
        votesCount = votesCount,
        votersCount = votersCount,
        ownVotes = ownVotes,
        hasVoted = hasVoted,
    )

/** This choice in its cached form. */
internal fun PollOption.toCached(): CachedPollOption = CachedPollOption(title = title, votesCount = votesCount)

/** The choice this holds. */
internal fun CachedPollOption.toOption(): PollOption = PollOption(title = title, votesCount = votesCount)

/** This reaction in its cached form. */
internal fun Reaction.toCached(): CachedReaction =
    CachedReaction(
        emoji = emoji,
        url = url,
        count = count,
        isMine = isMine,
    )

/** The reaction this holds. */
internal fun CachedReaction.toReaction(): Reaction =
    Reaction(
        emoji = emoji,
        url = url,
        count = count,
        isMine = isMine,
    )
