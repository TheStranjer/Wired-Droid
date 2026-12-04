package zone.thewired.droid.core.datastore

import kotlinx.serialization.Serializable
import zone.thewired.droid.core.model.Visibility
import kotlin.time.Instant

/** The stored form of a [StoredDraft], which cannot be serialized as it is. */
@Serializable
internal data class StoredDraftDto(
    /** What the draft answers. */
    val context: String,
    /** The text of the post. */
    val text: String = "",
    /** The content warning. */
    val spoilerText: String = "",
    /** Whether the content warning field is open. */
    val isSpoilerShown: Boolean = false,
    /** The [Visibility] name. */
    val visibility: String,
    /** Whether the media is marked sensitive. */
    val isSensitive: Boolean = false,
    /** Whether the text is Markdown. */
    val isMarkdown: Boolean = false,
    /** The attached files. */
    val media: List<StoredDraftMediaDto> = emptyList(),
    /** The poll, or null. */
    val poll: StoredDraftPollDto? = null,
    /** The handles the reply is addressed to. */
    val addressed: List<String> = emptyList(),
    /** The key that makes the server create the post once. */
    val idempotencyKey: String,
    /** Epoch milliseconds, or null. */
    val scheduledAt: Long? = null,
    /** The language of the post, or null. */
    val language: String? = null,
    /** Epoch milliseconds. */
    val savedAt: Long,
)

/** The stored form of a [StoredDraftMedia], field by field. */
@Serializable
internal data class StoredDraftMediaDto(
    /** Where the file is on the device. */
    val uri: String,
    /** The file's MIME type, or empty when unknown. */
    val mimeType: String = "",
    /** The description the reader wrote. */
    val description: String = "",
    /** The id the server gave the file, or null. */
    val mediaId: String? = null,
    /** The description the server has. */
    val sentDescription: String = "",
)

/** The stored form of a [StoredDraftPoll], field by field. */
@Serializable
internal data class StoredDraftPollDto(
    /** The choices, as typed. */
    val options: List<String>,
    /** How long the poll stays open, in seconds. */
    val durationSeconds: Int,
    /** Whether a voter may pick several choices. */
    val isMultipleChoice: Boolean = false,
)

/** This draft in its stored form. */
internal fun StoredDraft.toDto(): StoredDraftDto =
    StoredDraftDto(
        context = context,
        text = text,
        spoilerText = spoilerText,
        isSpoilerShown = isSpoilerShown,
        visibility = visibility.name,
        isSensitive = isSensitive,
        isMarkdown = isMarkdown,
        media = media.map { it.toDto() },
        poll = poll?.toDto(),
        addressed = addressed,
        idempotencyKey = idempotencyKey,
        scheduledAt = scheduledAt?.toEpochMilliseconds(),
        language = language,
        savedAt = savedAt.toEpochMilliseconds(),
    )

/** The draft this stored form describes. */
internal fun StoredDraftDto.toDraft(): StoredDraft =
    StoredDraft(
        context = context,
        text = text,
        spoilerText = spoilerText,
        isSpoilerShown = isSpoilerShown,
        visibility = visibility.toVisibility(),
        isSensitive = isSensitive,
        isMarkdown = isMarkdown,
        media = media.map { it.toMedia() },
        poll = poll?.toPoll(),
        addressed = addressed,
        idempotencyKey = idempotencyKey,
        scheduledAt = scheduledAt?.let { Instant.fromEpochMilliseconds(it) },
        language = language,
        savedAt = Instant.fromEpochMilliseconds(savedAt),
    )

/** This file in its stored form. */
private fun StoredDraftMedia.toDto(): StoredDraftMediaDto =
    StoredDraftMediaDto(
        uri = uri,
        mimeType = mimeType,
        description = description,
        mediaId = mediaId,
        sentDescription = sentDescription,
    )

/** The file this stored form describes. */
private fun StoredDraftMediaDto.toMedia(): StoredDraftMedia =
    StoredDraftMedia(
        uri = uri,
        mimeType = mimeType,
        description = description,
        mediaId = mediaId,
        sentDescription = sentDescription,
    )

/** This poll in its stored form. */
private fun StoredDraftPoll.toDto(): StoredDraftPollDto =
    StoredDraftPollDto(
        options = options,
        durationSeconds = durationSeconds,
        isMultipleChoice = isMultipleChoice,
    )

/** The poll this stored form describes. */
private fun StoredDraftPollDto.toPoll(): StoredDraftPoll =
    StoredDraftPoll(
        options = options,
        durationSeconds = durationSeconds,
        isMultipleChoice = isMultipleChoice,
    )

/** The visibility this stored name describes; an unknown name becomes followers only, never public. */
private fun String.toVisibility(): Visibility =
    Visibility.entries.firstOrNull { it.name == this } ?: Visibility.FollowersOnly
